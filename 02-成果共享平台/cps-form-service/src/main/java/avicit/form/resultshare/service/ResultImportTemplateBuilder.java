package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.ResultDictItemResponse;
import avicit.form.resultshare.dto.ResultFieldOptionResponse;
import avicit.form.resultshare.entity.ResultFieldDef;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFDataValidation;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成果导入模板生成器（09 设计 §2，T-R1）。
 *
 * <p>POI {@link XSSFWorkbook} 生成两个 Sheet：</p>
 * <ul>
 *   <li><b>Sheet1「数据」</b>：首列固定「行号」辅助定位错误行；数据列 = 该分类启用字段
 *       （剔除 ATTACHMENT 槽位，按 sortNo）。表头单元格 = 字段名，必填列前缀 {@code *} 且红字加粗；
 *       第 2 行放灰色斜体示例；SELECT/MULTI_SELECT/TAGS 列在数据区加显式下拉
 *       （STATIC 取 RS_FIELD_OPTION 的 optionLabel、DICT 取字典项 itemLabel，拼接 ≤255 字符才加）；
 *       DATE/DATETIME 列数据区设 {@code yyyy-mm-dd[/ hh:mm:ss]} 格式。</li>
 *   <li><b>Sheet2「填写说明」</b>：每字段一行 fieldKey｜字段名｜类型｜必填｜可选值｜示例，
 *       兼作表头歧义与超长下拉的兜底说明。</li>
 * </ul>
 *
 * @author resultshare Team
 * @since 2026-09-29
 */
@Service
public class ResultImportTemplateBuilder {

    /** 数据区下拉/日期格式作用到的最大行（含），0 起算，即 Excel 第 1000 行 */
    private static final int DATA_LAST_ROW = 999;

    /** 下拉显式列表的 Excel 硬上限（字符） */
    private static final int EXPLICIT_LIST_MAX = 255;

    /** 默认列宽（Excel 字符单位） */
    private static final int DEFAULT_COL_WIDTH = 18;

    /** 日期格式（Excel dataFormat） */
    private static final String DATE_FORMAT = "yyyy-mm-dd";

    /** 日期时间格式（Excel dataFormat） */
    private static final String DATETIME_FORMAT = "yyyy-mm-dd hh:mm:ss";

    @Autowired
    private IResultFieldDefService fieldDefService;

    @Autowired
    private IResultFieldOptionService fieldOptionService;

    @Autowired
    private IResultDictService dictService;

    /**
     * 生成模板并写出（对应类图 {@code +write(categoryId, out)}）。
     *
     * @param categoryId 分类主键（须存在且 CAN_HOLD_DATA=1，由控制器预检）
     * @param out        输出流（不关闭，由调用方管理）
     */
    @Transactional(readOnly = true)
    public void write(Long categoryId, OutputStream out) {
        XSSFWorkbook wb = build(categoryId);
        try {
            wb.write(out);
        } catch (IOException e) {
            throw new ResultShareException("模板写出失败: " + e.getMessage());
        } finally {
            try {
                wb.close();
            } catch (IOException ignore) {
                // 关闭失败不影响已写出的流
            }
        }
    }

    /**
     * 构建工作簿（对应类图 {@code -build(...)}）。
     *
     * @param categoryId 分类主键
     * @return 工作簿（调用方负责关闭）
     */
    private XSSFWorkbook build(Long categoryId) {
        List<ResultFieldDef> allDefs = fieldDefService.listEnabledByCategory(categoryId);
        List<ResultFieldDef> defs = new ArrayList<ResultFieldDef>();
        for (ResultFieldDef d : allDefs) {
            if (d == null || isAttachment(d)) {
                continue;
            }
            defs.add(d);
        }
        if (defs.isEmpty()) {
            throw new ResultShareException("该分类无启用字段，无法生成导入模板");
        }

        XSSFWorkbook wb = new XSSFWorkbook();
        Sheet dataSheet = wb.createSheet("数据");
        Sheet noteSheet = wb.createSheet("填写说明");

        // ===== 样式（一个工作簿内复用） =====
        Font boldFont = wb.createFont();
        boldFont.setBold(true);
        CellStyle headerStyle = wb.createCellStyle();
        headerStyle.setFont(boldFont);

        Font redBoldFont = wb.createFont();
        redBoldFont.setBold(true);
        redBoldFont.setColor(Font.COLOR_RED);
        CellStyle requiredHeaderStyle = wb.createCellStyle();
        requiredHeaderStyle.setFont(redBoldFont);

        Font exampleFont = wb.createFont();
        exampleFont.setItalic(true);
        exampleFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
        CellStyle exampleStyle = wb.createCellStyle();
        exampleStyle.setFont(exampleFont);

        CellStyle rowNoStyle = wb.createCellStyle();
        rowNoStyle.setFont(boldFont);
        rowNoStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        rowNoStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle dateStyle = wb.createCellStyle();
        dateStyle.setDataFormat(wb.createDataFormat().getFormat(DATE_FORMAT));

        CellStyle datetimeStyle = wb.createCellStyle();
        datetimeStyle.setDataFormat(wb.createDataFormat().getFormat(DATETIME_FORMAT));

        // ===== Sheet1「数据」 =====
        Row header = dataSheet.createRow(0);
        Cell rowNoHead = header.createCell(0);
        rowNoHead.setCellValue("行号");
        rowNoHead.setCellStyle(rowNoStyle);

        Row example = dataSheet.createRow(1);
        Cell rowNoExample = example.createCell(0);
        rowNoExample.setCellValue("示例");
        rowNoExample.setCellStyle(exampleStyle);

        for (int i = 0; i < defs.size(); i++) {
            ResultFieldDef def = defs.get(i);
            int col = i + 1;
            boolean required = "1".equals(def.getIsRequired());

            Cell headCell = header.createCell(col);
            headCell.setCellValue((required ? "*" : "") + def.getFieldName());
            headCell.setCellStyle(required ? requiredHeaderStyle : headerStyle);

            Cell exampleCell = example.createCell(col);
            exampleCell.setCellValue(exampleOf(def));
            exampleCell.setCellStyle(exampleStyle);

            // DATE/DATETIME 数据区整列格式
            CellStyle typed = dateCellStyleOf(def, dateStyle, datetimeStyle);
            if (typed != null) {
                for (int r = 1; r <= DATA_LAST_ROW; r++) {
                    if (dataSheet.getRow(r) == null) {
                        dataSheet.createRow(r);
                    }
                    Cell c = dataSheet.getRow(r).createCell(col);
                    c.setCellStyle(typed);
                }
            }

            // 选项下拉（SELECT / MULTI_SELECT / TAGS）
            addOptionValidation(dataSheet, def, col);

            // 列宽
            long w = def.getListWidth() == null ? DEFAULT_COL_WIDTH
                    : Math.min(Math.max(def.getListWidth().longValue(), 8L), 60L);
            dataSheet.setColumnWidth(col, (int) (w * 256));
        }
        dataSheet.setColumnWidth(0, 8 * 256);
        dataSheet.createFreezePane(0, 2);

        // ===== Sheet2「填写说明」 =====
        buildNoteSheet(wb, noteSheet, allDefs, headerStyle);
        return wb;
    }

    /** 填写说明页：每字段一行（含 ATTACHMENT，标注"走上传接口"） */
    private void buildNoteSheet(XSSFWorkbook wb, Sheet sheet, List<ResultFieldDef> defs, CellStyle headerStyle) {
        String[] titles = {"fieldKey", "字段名", "类型", "是否必填", "可选值", "填写示例"};
        Row head = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            Cell c = head.createCell(i);
            c.setCellValue(titles[i]);
            c.setCellStyle(headerStyle);
            sheet.setColumnWidth(i, 22 * 256);
        }
        int r = 1;
        for (ResultFieldDef def : defs) {
            Row row = sheet.createRow(r++);
            String typeLabel;
            try {
                typeLabel = FieldTypeEnum.of(def.getFieldType()).getLabel();
            } catch (ResultShareException e) {
                typeLabel = def.getFieldType();
            }
            boolean attachment = isAttachment(def);
            boolean required = "1".equals(def.getIsRequired()) && !attachment;

            row.createCell(0).setCellValue(safe(def.getFieldKey()));
            row.createCell(1).setCellValue(safe(def.getFieldName()));
            row.createCell(2).setCellValue(typeLabel + (attachment ? "（附件）" : ""));
            row.createCell(3).setCellValue(required ? "必填" : "选填");
            row.createCell(4).setCellValue(attachment
                    ? "附件走上传接口，不在数据列填写"
                    : optionTextOf(def));
            row.createCell(5).setCellValue(attachment ? "—" : exampleOf(def));
        }
    }

    /** 数据区第 1 列固定「行号」；其余列定义见类注释 */
    private void addOptionValidation(Sheet sheet, ResultFieldDef def, int col) {
        FieldTypeEnum type;
        try {
            type = FieldTypeEnum.of(def.getFieldType());
        } catch (ResultShareException e) {
            return;
        }
        if (!type.isOptionBased() && type != FieldTypeEnum.TAGS) {
            return;
        }
        List<String> labels = optionLabels(def);
        if (labels.isEmpty()) {
            return;
        }
        StringBuilder joined = new StringBuilder();
        for (String label : labels) {
            if (joined.length() > 0) {
                joined.append(",");
            }
            joined.append(label);
        }
        if (joined.length() > EXPLICIT_LIST_MAX) {
            return; // 超长则不加下拉，靠说明页 + 导入端强校验兜底（09 设计 §5.3）
        }
        String[] arr = labels.toArray(new String[0]);
        DataValidationHelper helper = sheet.getDataValidationHelper();
        DataValidationConstraint constraint = helper.createExplicitListConstraint(arr);
        CellRangeAddressList regions = new CellRangeAddressList(2, DATA_LAST_ROW, col, col);
        DataValidation validation = helper.createValidation(constraint, regions);
        if (validation instanceof XSSFDataValidation) {
            // 单选列阻断非法值；多值列（MULTI_SELECT/TAGS 允许逗号分隔）只作参考不阻断
            boolean multi = type == FieldTypeEnum.MULTI_SELECT || type == FieldTypeEnum.TAGS;
            ((XSSFDataValidation) validation).setSuppressDropDownArrow(true);
            validation.setShowErrorBox(!multi);
            if (!multi) {
                validation.createErrorBox("无效选项", "请从下拉列表中选择合法选项");
            }
        }
        sheet.addValidationData(validation);
    }

    /** 该字段的选项显示名列表（STATIC → optionLabel；DICT → itemLabel） */
    private List<String> optionLabels(ResultFieldDef def) {
        List<String> out = new ArrayList<String>();
        if ("DICT".equalsIgnoreCase(def.getOptionsSource())) {
            for (ResultDictItemResponse item : dictService.listByCode(def.getDictCode())) {
                String label = item.getItemLabel() != null && !item.getItemLabel().trim().isEmpty()
                        ? item.getItemLabel().trim()
                        : (item.getItemValue() == null ? "" : item.getItemValue().trim());
                if (!label.isEmpty()) {
                    out.add(label);
                }
            }
        } else if ("STATIC".equalsIgnoreCase(def.getOptionsSource()) && def.getId() != null) {
            for (ResultFieldOptionResponse o : fieldOptionService.options(def.getId())) {
                String label = o.getOptionLabel() != null && !o.getOptionLabel().trim().isEmpty()
                        ? o.getOptionLabel().trim()
                        : (o.getOptionValue() == null ? "" : o.getOptionValue().trim());
                if (!label.isEmpty()) {
                    out.add(label);
                }
            }
        }
        return out;
    }

    /** 说明页"可选值"文案 */
    private String optionTextOf(ResultFieldDef def) {
        FieldTypeEnum type;
        try {
            type = FieldTypeEnum.of(def.getFieldType());
        } catch (ResultShareException e) {
            return "任意文本";
        }
        if (!type.isOptionBased() && type != FieldTypeEnum.TAGS) {
            return "任意文本";
        }
        List<String> labels = optionLabels(def);
        if (labels.isEmpty()) {
            return "（选项为空，请填写任意文本）";
        }
        StringBuilder sb = new StringBuilder();
        for (String label : labels) {
            if (sb.length() > 0) {
                sb.append(" / ");
            }
            sb.append(label);
        }
        boolean multi = type == FieldTypeEnum.MULTI_SELECT || type == FieldTypeEnum.TAGS;
        return sb.toString() + (multi ? "（多值用逗号分隔）" : "");
    }

    /** 按类型给出示例文案（不含真实数据） */
    private String exampleOf(ResultFieldDef def) {
        FieldTypeEnum type;
        try {
            type = FieldTypeEnum.of(def.getFieldType());
        } catch (ResultShareException e) {
            return "文本示例";
        }
        switch (type) {
            case NUMBER:
                return "123";
            case DATE:
                return "2026-01-01";
            case DATETIME:
                return "2026-01-01 08:00:00";
            case TEXTAREA:
                return "多行文本示例";
            case RICH_TEXT:
                return "富文本示例";
            case MULTI_SELECT:
                return firstOptionLabel(def) + "," + firstOptionLabel(def);
            case TAGS:
                return "标签1,标签2";
            default:
                if (type.isOptionBased()) {
                    return firstOptionLabel(def);
                }
                return "文本示例";
        }
    }

    private String firstOptionLabel(ResultFieldDef def) {
        List<String> labels = optionLabels(def);
        return labels.isEmpty() ? "选项" : labels.get(0);
    }

    private static CellStyle dateCellStyleOf(ResultFieldDef def, CellStyle dateStyle, CellStyle datetimeStyle) {
        String t = def.getFieldType();
        if (FieldTypeEnum.DATE.getCode().equalsIgnoreCase(t)) {
            return dateStyle;
        }
        if (FieldTypeEnum.DATETIME.getCode().equalsIgnoreCase(t)) {
            return datetimeStyle;
        }
        return null;
    }

    private static boolean isAttachment(ResultFieldDef def) {
        return def.getFieldType() != null && FieldTypeEnum.isValid(def.getFieldType())
                && FieldTypeEnum.of(def.getFieldType()).isAttachment();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
