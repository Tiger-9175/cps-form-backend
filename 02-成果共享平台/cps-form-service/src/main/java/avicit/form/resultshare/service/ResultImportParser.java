package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.RecordImportResult;
import avicit.form.resultshare.dto.ResultDictItemResponse;
import avicit.form.resultshare.dto.ResultFieldOptionResponse;
import avicit.form.resultshare.entity.ResultFieldDef;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 成果批量导入 Excel 解析器（09 设计 §3.2，T-R2）。
 *
 * <p>纯 POI 读 + {@link DataFormatter} 取值（防 {@code 123.0}）。解析规则：</p>
 * <ul>
 *   <li>表头逐列与 {@code listEnabledByCategory} 的字段名比对（忽略 {@code *} 前缀）；
 *       未知列 / 缺列 / 分类内字段重名 → <b>整体拒绝</b>（抛 {@link ResultShareException}）；
 *       用户手工补的 ATTACHMENT 列忽略。</li>
 *   <li>数据起始行按第 2 行首列动态判定（==「示例」→ 从第 3 行起；否则从第 2 行起），
 *       以兼容用户删除模板示例行的情况；整行空白跳过；无数据行 → 抛文件级异常；单次 ≤500 行。</li>
 *   <li>逐格校验：必填 / NUMBER 可解析 / DATE·DATETIME 格式 / 文本 ≤2000 / 选项合法性
 *       （label 或 value 均接受，<b>存库归一为 value</b>，与前端下拉提交 optionValue 一致）。</li>
 *   <li>多值（MULTI_SELECT/TAGS）按 {@code [,，;；、]} 拆分（09 设计 §3.2），归一后用 {@code ,} 拼接
 *       —— {@code ResultRecordServiceImpl.resolveValues} 的 {@code splitMulti([,，;；])} 可正确还原。</li>
 * </ul>
 *
 * <p>行级错误记入 {@link ParseOutcome}（不抛异常），由 {@link ResultRecordImportService} 汇总。</p>
 *
 * @author resultshare Team
 * @since 2026-09-29
 */
@Service
public class ResultImportParser {

    /** 单次导入上限（09 设计 §3.1 / 决策 U3） */
    private static final int MAX_ROWS = 500;

    /** 文本长度上限（超限报错） */
    private static final int MAX_TEXT_LEN = 2000;

    /** 多值分隔符（含顿号，09 设计 §3.2） */
    private static final String MULTI_SPLIT = "[,，;；、]";

    /** 表头首列固定名 */
    private static final String ROW_NO_HEADER = "行号";

    /** 模板第 2 行（index 1）首列的「示例」标记；用于动态判定数据起始行 */
    private static final String ROW_NO_EXAMPLE = "示例";

    @Autowired
    private IResultFieldOptionService fieldOptionService;

    @Autowired
    private IResultDictService dictService;

    /**
     * 解析上传的 xlsx（对应类图 {@code +parse(xlsx, defs)}）。
     *
     * @param in   xlsx 输入流（本方法负责关闭工作簿，不关闭外层流）
     * @param defs 当前分类启用字段定义（按 sortNo）
     * @return 解析结果：合法行 + 行级错误
     * @throws ResultShareException 文件级错误（表头不符 / 重名字段 / 超 500 行 / 无数据行）
     */
    @Transactional(readOnly = true)
    public ParseOutcome parse(InputStream in, List<ResultFieldDef> defs) {
        // ---- 文件级预检：分类内非附件字段重名 → 整体拒绝（09 设计 §3.2 / §5.2）----
        Set<String> seen = new HashSet<String>();
        for (ResultFieldDef d : defs) {
            if (d == null || isAttachment(d) || d.getFieldName() == null) {
                continue;
            }
            if (!seen.add(d.getFieldName().trim())) {
                throw new ResultShareException("该分类存在重名字段「" + d.getFieldName()
                        + "」，无法按字段名定位列，请先修正字段配置再导入");
            }
        }

        Workbook wb = null;
        try {
            wb = new XSSFWorkbook(in);
            if (wb.getNumberOfSheets() == 0) {
                throw new ResultShareException("文件中没有任何工作表");
            }
            return doParse(wb.getSheetAt(0), defs);
        } catch (ResultShareException e) {
            throw e;
        } catch (Exception e) {
            throw new ResultShareException("读取 Excel 失败，请确认上传的是 .xlsx 文件: " + e.getMessage());
        } finally {
            if (wb != null) {
                try {
                    wb.close();
                } catch (Exception ignore) {
                    // 关闭失败不影响解析结果
                }
            }
        }
    }

    private ParseOutcome doParse(Sheet sheet, List<ResultFieldDef> defs) {
        DataFormatter fmt = new DataFormatter();
        Row header = sheet.getRow(0);
        if (header == null) {
            throw new ResultShareException("文件为空或缺少表头行，请使用系统生成的导入模板");
        }
        List<ColumnMapping> columns = matchHeaders(header, fmt, defs);

        ParseOutcome outcome = new ParseOutcome();
        Map<String, OptionSet> optionCache = new HashMap<String, OptionSet>();
        int lastRowNum = sheet.getLastRowNum();
        // 数据起始行按内容判定：模板第 2 行首列 == 「示例」时数据从 index 2 起；
        // 用户删掉示例行时（首列非「示例」/ 该行为空）数据从 index 1 起 —— 避免静默跳过首行数据。
        int firstDataRow = resolveFirstDataRow(sheet, fmt);
        int totalRows = 0;
        for (int r = firstDataRow; r <= lastRowNum; r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            int rowNo = r + 1;
            ParsedRow parsed = readRow(row, rowNo, columns, fmt, optionCache, outcome.errors);
            if (parsed == null) {
                continue; // 整行空白，跳过且不计数
            }
            totalRows++;
            if (parsed.values != null) {
                outcome.rows.add(parsed);
            }
        }
        if (totalRows > MAX_ROWS) {
            throw new ResultShareException("单次导入不能超过 " + MAX_ROWS
                    + " 行（当前 " + totalRows + " 行），请分批导入");
        }
        // 无数据行属文件级错误（契约见 parse 的 @throws）：避免"成功导入 0 条"的静默假成功
        if (totalRows == 0) {
            throw new ResultShareException("未读取到任何数据行：请把数据填写在表头下方的第一行起"
                    + "（模板的「示例」行可保留也可删除），并确认填写在第 1 个工作表");
        }
        outcome.totalRows = totalRows;
        return outcome;
    }

    /**
     * 判定数据起始行（0 起算）：物理第 2 行（index 1）第 0 列文本为「示例」→ index 2；
     * 否则（用户删除示例行、或该行/单元格为空）→ index 1。表头固定在 index 0，不受影响。
     */
    private static int resolveFirstDataRow(Sheet sheet, DataFormatter fmt) {
        Row row1 = sheet.getRow(1);
        if (row1 == null) {
            return 1;
        }
        Cell cell0 = row1.getCell(0);
        if (cell0 == null) {
            return 1;
        }
        return ROW_NO_EXAMPLE.equals(fmt.formatCellValue(cell0).trim()) ? 2 : 1;
    }

    /**
     * 表头匹配（09 设计 §3.2 第一条）：忽略 {@code *} 前缀逐列比对；
     * 未知列 / 空表头列 / 缺列均整体拒绝；ATTACHMENT 列忽略。
     */
    private List<ColumnMapping> matchHeaders(Row header, DataFormatter fmt, List<ResultFieldDef> defs) {
        Map<String, ResultFieldDef> byName = new HashMap<String, ResultFieldDef>();
        for (ResultFieldDef d : defs) {
            if (d == null || isAttachment(d) || d.getFieldName() == null) {
                continue;
            }
            byName.put(d.getFieldName().trim(), d);
        }

        List<ColumnMapping> columns = new ArrayList<ColumnMapping>();
        Set<String> mappedKeys = new HashSet<String>();
        short lastCol = header.getLastCellNum();
        if (lastCol <= 0) {
            throw new ResultShareException("表头行为空，请使用系统生成的导入模板");
        }
        for (int c = 0; c < lastCol; c++) {
            Cell cell = header.getCell(c);
            String head = cell == null ? "" : fmt.formatCellValue(cell).trim();
            if (head.isEmpty()) {
                throw new ResultShareException("表头第 " + (c + 1) + " 列为空，请使用系统生成的导入模板");
            }
            if (ROW_NO_HEADER.equals(head)) {
                columns.add(new ColumnMapping(c, null)); // 行号列：仅占位
                continue;
            }
            String bare = head.startsWith("*") ? head.substring(1).trim() : head;
            ResultFieldDef def = byName.get(bare);
            if (def == null) {
                throw new ResultShareException("表头列「" + bare + "」与当前字段配置不一致，请重新下载模板");
            }
            columns.add(new ColumnMapping(c, def));
            mappedKeys.add(def.getFieldKey());
        }
        // 缺列整体拒绝（模板与字段定义必须一一对应）
        for (ResultFieldDef d : defs) {
            if (d == null || isAttachment(d)) {
                continue;
            }
            if (!mappedKeys.contains(d.getFieldKey())) {
                throw new ResultShareException("模板缺少列「" + d.getFieldName() + "」，请重新下载模板");
            }
        }
        return columns;
    }

    /**
     * 读一行：整行空白返回 null；有错返回 {@code values == null} 的行（仅携带行号）；
     * 合法返回带归一化值映射的行。
     */
    private ParsedRow readRow(Row row, int rowNo, List<ColumnMapping> columns, DataFormatter fmt,
                              Map<String, OptionSet> optionCache, List<RecordImportResult.ImportRowError> errors) {
        boolean anyValue = false;
        List<RecordImportResult.ImportRowError> rowErrors = new ArrayList<RecordImportResult.ImportRowError>();
        Map<String, String> values = new LinkedHashMap<String, String>();

        for (ColumnMapping cm : columns) {
            if (cm.def == null) {
                continue;
            }
            Cell cell = row.getCell(cm.index);
            String raw = cell == null ? "" : fmt.formatCellValue(cell).trim();
            if (!raw.isEmpty()) {
                anyValue = true;
            }
        }
        // 整行空白：跳过且不计数（必须在必填校验之前 —— 模板预留样式行的空行不算数据）
        if (!anyValue) {
            return null;
        }

        for (ColumnMapping cm : columns) {
            if (cm.def == null) {
                continue;
            }
            Cell cell = row.getCell(cm.index);
            String raw = cell == null ? "" : fmt.formatCellValue(cell).trim();
            List<String> err = new ArrayList<String>(1);
            String normalized = normalizeValue(cm.def, raw, optionCache, err);
            if (!err.isEmpty()) {
                rowErrors.add(new RecordImportResult.ImportRowError(rowNo, cm.def.getFieldName(), err.get(0)));
            }
            if (normalized != null && !normalized.isEmpty()) {
                values.put(cm.def.getFieldKey(), normalized);
            }
        }

        ParsedRow parsed = new ParsedRow();
        parsed.rowNo = rowNo;
        if (rowErrors.isEmpty()) {
            parsed.values = values;
        } else {
            errors.addAll(rowErrors); // 行无效：值置空，不进入导入循环
        }
        return parsed;
    }

    /**
     * 单格校验与归一化（09 设计 §3.2 校验表）。
     *
     * @param def       字段定义
     * @param raw       原始字符串（已 trim）
     * @param cache     本次解析内的选项缓存
     * @param errHolder 输出：第一条错误文案；无错为空
     * @return 归一化后的入库值；空值 / 出错返回 null
     */
    private String normalizeValue(ResultFieldDef def, String raw,
                                  Map<String, OptionSet> cache, List<String> errHolder) {
        FieldTypeEnum type = FieldTypeEnum.of(def.getFieldType());
        if (raw.isEmpty()) {
            if ("1".equals(def.getIsRequired())) {
                errHolder.add("必填字段为空");
            }
            return null;
        }
        switch (type) {
            case NUMBER:
                try {
                    new BigDecimal(raw);
                } catch (NumberFormatException e) {
                    errHolder.add("必须是数字: " + raw);
                    return null;
                }
                return raw;
            case DATE:
                if (!isParsableDate(raw, "yyyy-MM-dd")) {
                    errHolder.add("日期格式应为 yyyy-MM-dd: " + raw);
                    return null;
                }
                return raw;
            case DATETIME:
                if (!isParsableDate(raw, "yyyy-MM-dd HH:mm:ss") && !isParsableDate(raw, "yyyy-MM-dd")) {
                    errHolder.add("日期时间格式应为 yyyy-MM-dd HH:mm:ss: " + raw);
                    return null;
                }
                return raw;
            case TEXT:
            case TEXTAREA:
            case RICH_TEXT:
                if (raw.length() > MAX_TEXT_LEN) {
                    errHolder.add("超过 " + MAX_TEXT_LEN + " 字符上限");
                    return null;
                }
                return raw;
            case SELECT:
            case MULTI_SELECT:
            case TAGS:
                return normalizeOptionValue(def, raw, cache, errHolder);
            default:
                // USER/ORG 已降级 TEXT 存储；其余类型按文本处理
                return raw;
        }
    }

    /** 选项类字段：label 或 value 均接受，归一为 value；多值拆分后逐个归一再以 "," 拼接 */
    private String normalizeOptionValue(ResultFieldDef def, String raw,
                                        Map<String, OptionSet> cache, List<String> errHolder) {
        OptionSet set = cache.get(def.getFieldKey());
        if (set == null) {
            set = loadOptionSet(def);
            cache.put(def.getFieldKey(), set);
        }
        // 选项集为空（optionsSource=NONE 或字典/静态选项未配置）→ 与模板说明页"任意文本"一致，按自由文本放行
        if (set.legal.isEmpty()) {
            return raw;
        }
        boolean multi = FieldTypeEnum.MULTI_SELECT.getCode().equalsIgnoreCase(def.getFieldType())
                || FieldTypeEnum.TAGS.getCode().equalsIgnoreCase(def.getFieldType());
        List<String> normalized = new ArrayList<String>();
        if (multi) {
            for (String part : raw.split(MULTI_SPLIT)) {
                String s = part.trim();
                if (s.isEmpty()) {
                    continue;
                }
                String canonical = set.normalize(s);
                if (canonical == null) {
                    errHolder.add("值不在可选范围内: " + s);
                    return null;
                }
                normalized.add(canonical);
            }
            if (normalized.isEmpty()) {
                errHolder.add("值不在可选范围内: " + raw);
                return null;
            }
        } else {
            String canonical = set.normalize(raw);
            if (canonical == null) {
                errHolder.add("值不在可选范围内: " + raw);
                return null;
            }
            normalized.add(canonical);
        }
        StringBuilder sb = new StringBuilder();
        for (String v : normalized) {
            if (sb.length() > 0) {
                sb.append(",");
            }
            sb.append(v);
        }
        return sb.toString();
    }

    /** 加载字段选项集合（STATIC → RS_FIELD_OPTION；DICT → 字典项） */
    private OptionSet loadOptionSet(ResultFieldDef def) {
        OptionSet set = new OptionSet();
        if ("DICT".equalsIgnoreCase(def.getOptionsSource())) {
            for (ResultDictItemResponse item : dictService.listByCode(def.getDictCode())) {
                set.add(item.getItemValue(), item.getItemLabel());
            }
        } else if ("STATIC".equalsIgnoreCase(def.getOptionsSource()) && def.getId() != null) {
            for (ResultFieldOptionResponse o : fieldOptionService.options(def.getId())) {
                set.add(o.getOptionValue(), o.getOptionLabel());
            }
        }
        return set;
    }

    private static boolean isParsableDate(String value, String pattern) {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern);
        sdf.setLenient(false);
        try {
            sdf.parse(value);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    private static boolean isAttachment(ResultFieldDef def) {
        return def.getFieldType() != null && FieldTypeEnum.isValid(def.getFieldType())
                && FieldTypeEnum.of(def.getFieldType()).isAttachment();
    }

    // ==================== 内部结构 ====================

    /** 列映射：Excel 列号 → 字段定义（def 为 null 表示「行号」占位列） */
    static class ColumnMapping {
        final int index;
        final ResultFieldDef def;

        ColumnMapping(int index, ResultFieldDef def) {
            this.index = index;
            this.def = def;
        }
    }

    /** 解析出的单行 */
    static class ParsedRow {
        /** Excel 物理行号（1 起算） */
        int rowNo;
        /** 归一化值映射（fieldKey → 值）；行有错时为 null */
        Map<String, String> values;

        int getRowNo() {
            return rowNo;
        }

        Map<String, String> getValues() {
            return values;
        }
    }

    /** 选项集合：legal = value ∪ label；normalize = label → value */
    static class OptionSet {
        final Set<String> legal = new HashSet<String>();
        final Map<String, String> labelToValue = new HashMap<String, String>();

        void add(String value, String label) {
            if (value != null && !value.trim().isEmpty()) {
                legal.add(value.trim());
                if (label != null && !label.trim().isEmpty()) {
                    String l = label.trim();
                    legal.add(l);
                    labelToValue.put(l, value.trim());
                }
            }
        }

        /** 输入 label 或 value → 归一 value；非法输入返回 null */
        String normalize(String input) {
            String s = input == null ? "" : input.trim();
            if (legal.contains(s)) {
                return labelToValue.containsKey(s) ? labelToValue.get(s) : s;
            }
            return null;
        }
    }

    /** 解析结果（对应时序图 P-->>C: rows + 行级错误） */
    public static class ParseOutcome {
        /** 合法行（按出现顺序） */
        final List<ParsedRow> rows = new ArrayList<ParsedRow>();
        /** 行级错误 */
        final List<RecordImportResult.ImportRowError> errors =
                new ArrayList<RecordImportResult.ImportRowError>();
        /** 数据行总数（含失败行，不含整行空白） */
        int totalRows;

        public List<ParsedRow> getRows() {
            return rows;
        }

        public List<RecordImportResult.ImportRowError> getErrors() {
            return errors;
        }

        public int getTotalRows() {
            return totalRows;
        }
    }
}
