package avicit.form.resultshare.service;

import avicit.form.resultshare.dto.ResultCockpitRecentItem;
import avicit.form.resultshare.dto.ResultCockpitResponse;
import avicit.form.resultshare.entity.ResultStatSnapshot;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 成果概览 / 驾驶舱 Excel 导出（POI 多 sheet）。
 *
 * <p>用于汇报取数：一次导出一个工作簿，9 个 sheet 对应驾驶舱 8 个区块 + 最近更新。</p>
 *
 * <p>中文标签集中在本类的字典里，SQL 侧不出现任何中文常量，
 * 避免"改文案要动 SQL"。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Service
public class ResultCockpitExportService {

    /** KPI 指标中文名 */
    private static final Map<String, String> KPI_LABELS = new LinkedHashMap<String, String>();

    /** 关键字段中文名 */
    private static final Map<String, String> QUALITY_LABELS = new LinkedHashMap<String, String>();

    /** 单位 / 负责人为空的占位符（与 SQL 中的 '#NA' 对应） */
    private static final String NULL_MARK = "#NA";

    static {
        KPI_LABELS.put("TOTAL", "成果总量");
        KPI_LABELS.put("NEW_YEAR", "本年新增");
        KPI_LABELS.put("CAT_CNT", "覆盖成果类型");
        KPI_LABELS.put("ORG_CNT", "覆盖主承单位");
        KPI_LABELS.put("ATT_CNT", "附件材料数");
        KPI_LABELS.put("PENDING_PUB", "待发布");
        KPI_LABELS.put("PENDING_FILL", "待完善");

        QUALITY_LABELS.put("RESULT_CODE", "成果编号");
        QUALITY_LABELS.put("RESULT_NAME", "成果名称");
        QUALITY_LABELS.put("YEAR_NO", "年度");
        QUALITY_LABELS.put("OWNER_USER", "负责人");
        QUALITY_LABELS.put("OWNER_ORG", "主承单位");
    }

    @Autowired
    private ResultCockpitService cockpitService;

    /**
     * 导出驾驶舱工作簿。
     *
     * @param perspective 视角 BUSINESS / ADMIN
     * @param out         输出流（调用方负责关闭）
     * @throws IOException 写失败
     */
    public void export(String perspective, OutputStream out) throws IOException {
        ResultCockpitResponse data = cockpitService.load(perspective);
        XSSFWorkbook wb = new XSSFWorkbook();
        try {
            CellStyle head = headStyle(wb);
            CellStyle plain = plainStyle(wb);

            String viewName = ResultCockpitService.PERSPECTIVE_ADMIN.equals(data.getPerspective())
                    ? "管理端（含草稿）" : "业务端（仅已发布）";
            List<String> title = new ArrayList<String>();
            title.add("成果概览报表");
            title.add("数据截至：" + safe(data.getStatTime()) + "    视角：" + viewName
                    + "    快照批次：" + safe(data.getSnapshotNo()));

            writeKpi(wb, head, plain, data, title);
            writeCategory(wb, head, plain, data);
            writeYear(wb, head, plain, data);
            writeTop(wb, head, plain, data, "DIST_ORG", "主承单位TOP", "主承单位");
            writeTop(wb, head, plain, data, "DIST_OWNER", "负责人TOP", "负责人");
            writeTrend(wb, head, plain, data);
            writeQuality(wb, head, plain, data);
            writeSourceMix(wb, head, plain, data);
            writeRecent(wb, head, plain, data);

            wb.write(out);
        } finally {
            wb.close();
        }
    }

    // ==================== 各 sheet ====================

    private void writeKpi(XSSFWorkbook wb, CellStyle head, CellStyle plain,
                          ResultCockpitResponse data, List<String> title) {
        Sheet s = createSheet(wb, "概览指标", title, new String[]{"指标", "数值", "说明"}, head, plain);
        int idx = title.size() + 1;
        for (ResultStatSnapshot row : block(data, "KPI")) {
            String label = KPI_LABELS.get(row.getMetricCode());
            writeRow(s, idx++, label == null ? row.getMetricCode() : label,
                    num(row.getMetricValueNum()), kpiDesc(row.getMetricCode()));
        }
        autosize(s, 3);
    }

    private void writeCategory(XSSFWorkbook wb, CellStyle head, CellStyle plain, ResultCockpitResponse data) {
        Sheet s = createSheet(wb, "类型分布", null,
                new String[]{"成果类型", "数量", "占比", "节点类型"}, head, plain);
        long total = sum(data, "DIST_CATEGORY");
        int idx = 1;
        for (ResultStatSnapshot row : sortedDesc(block(data, "DIST_CATEGORY"))) {
            writeRow(s, idx++, label(row.getDimLabel()),
                    num(row.getMetricValueNum()), percent(row.getMetricValueNum(), total),
                    "SELF".equals(row.getExtAttr()) ? "本级直属" : "末级");
        }
        autosize(s, 4);
    }

    private void writeYear(XSSFWorkbook wb, CellStyle head, CellStyle plain, ResultCockpitResponse data) {
        Sheet s = createSheet(wb, "年度分布", null, new String[]{"年度", "数量", "占比"}, head, plain);
        long total = sum(data, "DIST_YEAR");
        int idx = 1;
        for (ResultStatSnapshot row : block(data, "DIST_YEAR")) {
            writeRow(s, idx++, label(row.getDimKey()),
                    num(row.getMetricValueNum()), percent(row.getMetricValueNum(), total));
        }
        autosize(s, 3);
    }

    private void writeTop(XSSFWorkbook wb, CellStyle head, CellStyle plain,
                          ResultCockpitResponse data, String blockCode,
                          String sheetName, String dimTitle) {
        Sheet s = createSheet(wb, sheetName, null,
                new String[]{"排名", dimTitle, "数量", "占比"}, head, plain);
        long total = sum(data, blockCode);
        int idx = 1;
        int rank = 1;
        for (ResultStatSnapshot row : block(data, blockCode)) {
            writeRow(s, idx++, String.valueOf(rank++),
                    label(row.getDimLabel()), num(row.getMetricValueNum()),
                    percent(row.getMetricValueNum(), total));
        }
        autosize(s, 4);
    }

    private void writeTrend(XSSFWorkbook wb, CellStyle head, CellStyle plain, ResultCockpitResponse data) {
        Sheet s = createSheet(wb, "月度趋势", null, new String[]{"月份", "新增", "累计"}, head, plain);
        Map<String, Long> addMap = new LinkedHashMap<String, Long>();
        Map<String, Long> cumMap = new LinkedHashMap<String, Long>();
        for (ResultStatSnapshot row : block(data, "TREND")) {
            long v = row.getMetricValueNum() == null ? 0L : row.getMetricValueNum().longValue();
            if ("TOTAL".equals(row.getMetricCode())) {
                addMap.put(row.getDimKey(), Long.valueOf(v));
            } else if ("CUM".equals(row.getMetricCode())) {
                cumMap.put(row.getDimKey(), Long.valueOf(v));
            }
        }
        int idx = 1;
        for (Map.Entry<String, Long> e : addMap.entrySet()) {
            Long cum = cumMap.get(e.getKey());
            writeRow(s, idx++, e.getKey(), String.valueOf(e.getValue()),
                    cum == null ? "" : String.valueOf(cum));
        }
        autosize(s, 3);
    }

    private void writeQuality(XSSFWorkbook wb, CellStyle head, CellStyle plain, ResultCockpitResponse data) {
        Sheet s = createSheet(wb, "数据完整度", null,
                new String[]{"关键字段", "已填写", "总数", "完整率"}, head, plain);
        long total = 0L;
        for (ResultStatSnapshot row : block(data, "KPI")) {
            if ("TOTAL".equals(row.getMetricCode()) && row.getMetricValueNum() != null) {
                total = row.getMetricValueNum().longValue();
            }
        }
        int idx = 1;
        for (ResultStatSnapshot row : block(data, "QUALITY")) {
            String label = QUALITY_LABELS.get(row.getDimKey());
            long filled = row.getMetricValueNum() == null ? 0L : row.getMetricValueNum().longValue();
            writeRow(s, idx++, label == null ? row.getDimKey() : label,
                    String.valueOf(filled), String.valueOf(total),
                    total == 0 ? "-" : percent(BigDecimal.valueOf(filled), total));
        }
        autosize(s, 4);
    }

    private void writeSourceMix(XSSFWorkbook wb, CellStyle head, CellStyle plain, ResultCockpitResponse data) {
        Sheet s = createSheet(wb, "来源构成", null, new String[]{"来源", "数量", "占比"}, head, plain);
        long total = sum(data, "SOURCE_MIX");
        int idx = 1;
        for (ResultStatSnapshot row : block(data, "SOURCE_MIX")) {
            String key = row.getDimKey();
            String label = "MANUAL".equals(key) ? "人工录入" : ("SYNC".equals(key) ? "数据采集" : label(key));
            writeRow(s, idx++, label, num(row.getMetricValueNum()),
                    percent(row.getMetricValueNum(), total));
        }
        autosize(s, 3);
    }

    private void writeRecent(XSSFWorkbook wb, CellStyle head, CellStyle plain, ResultCockpitResponse data) {
        Sheet s = createSheet(wb, "最近更新", null,
                new String[]{"成果编号", "成果名称", "所属类型", "主承单位", "负责人", "状态", "更新时间"},
                head, plain);
        int idx = 1;
        List<ResultCockpitRecentItem> list = data.getRecent();
        if (list != null) {
            for (ResultCockpitRecentItem item : list) {
                writeRow(s, idx++, safe(item.getResultCode()), safe(item.getResultName()),
                        safe(item.getCategoryName()), label(item.getOwnerOrg()),
                        label(item.getOwnerUser()), statusText(item.getStatus()),
                        safe(item.getUpdateTime()));
            }
        }
        autosize(s, 7);
    }

    // ==================== POI 辅助 ====================

    private Sheet createSheet(XSSFWorkbook wb, String name, List<String> titleLines,
                              String[] headers, CellStyle head, CellStyle plain) {
        Sheet s = wb.createSheet(name);
        int rowIdx = 0;
        if (titleLines != null && !titleLines.isEmpty()) {
            for (int i = 0; i < titleLines.size(); i++) {
                Row r = s.createRow(rowIdx++);
                Cell c = r.createCell(0);
                c.setCellValue(titleLines.get(i));
                if (i == 0) {
                    Font f = wb.createFont();
                    f.setBold(true);
                    f.setFontHeightInPoints((short) 14);
                    CellStyle titleStyle = wb.createCellStyle();
                    titleStyle.setFont(f);
                    c.setCellStyle(titleStyle);
                } else {
                    c.setCellStyle(plain);
                }
            }
            rowIdx++; // 空一行
        }
        Row hr = s.createRow(rowIdx);
        for (int i = 0; i < headers.length; i++) {
            Cell c = hr.createCell(i);
            c.setCellValue(headers[i]);
            c.setCellStyle(head);
        }
        s.createFreezePane(0, rowIdx + 1);
        return s;
    }

    private void writeRow(Sheet s, int rowIdx, String... values) {
        Row r = s.createRow(rowIdx);
        for (int i = 0; i < values.length; i++) {
            Cell c = r.createCell(i);
            c.setCellValue(values[i] == null ? "" : values[i]);
        }
    }

    private CellStyle headStyle(XSSFWorkbook wb) {
        Font f = wb.createFont();
        f.setBold(true);
        f.setColor(IndexedColors.WHITE.getIndex());
        CellStyle cs = wb.createCellStyle();
        cs.setFont(f);
        cs.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cs.setAlignment(HorizontalAlignment.CENTER);
        cs.setVerticalAlignment(VerticalAlignment.CENTER);
        cs.setBorderBottom(BorderStyle.THIN);
        return cs;
    }

    private CellStyle plainStyle(XSSFWorkbook wb) {
        CellStyle cs = wb.createCellStyle();
        cs.setVerticalAlignment(VerticalAlignment.CENTER);
        return cs;
    }

    private void autosize(Sheet s, int cols) {
        for (int i = 0; i < cols; i++) {
            s.autoSizeColumn(i);
            int w = s.getColumnWidth(i);
            s.setColumnWidth(i, Math.min(255 * 256, Math.max(w + 512, 12 * 256)));
        }
    }

    // ==================== 数据辅助 ====================

    private static List<ResultStatSnapshot> block(ResultCockpitResponse data, String code) {
        List<ResultStatSnapshot> list = data.getBlocks().get(code);
        return list == null ? new ArrayList<ResultStatSnapshot>() : list;
    }

    private static List<ResultStatSnapshot> sortedDesc(List<ResultStatSnapshot> rows) {
        List<ResultStatSnapshot> copy = new ArrayList<ResultStatSnapshot>(rows);
        copy.sort((a, b) -> {
            BigDecimal va = a.getMetricValueNum() == null ? BigDecimal.ZERO : a.getMetricValueNum();
            BigDecimal vb = b.getMetricValueNum() == null ? BigDecimal.ZERO : b.getMetricValueNum();
            return vb.compareTo(va);
        });
        return copy;
    }

    private static long sum(ResultCockpitResponse data, String blockCode) {
        long total = 0L;
        for (ResultStatSnapshot row : block(data, blockCode)) {
            if (row.getMetricValueNum() != null) {
                total += row.getMetricValueNum().longValue();
            }
        }
        return total;
    }

    private static String num(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }

    private static String percent(BigDecimal part, long total) {
        if (total <= 0 || part == null) {
            return "-";
        }
        return part.multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                .toPlainString() + "%";
    }

    /** 未填写占位符翻译 */
    private static String label(String v) {
        if (v == null || v.trim().isEmpty()) {
            return "";
        }
        return NULL_MARK.equals(v) ? "未填写" : v;
    }

    private static String safe(String v) {
        return v == null ? "" : v;
    }

    private static String statusText(String status) {
        if ("PUBLISHED".equals(status)) {
            return "已发布";
        }
        if ("DRAFT".equals(status)) {
            return "草稿";
        }
        if ("UNPUBLISHED".equals(status)) {
            return "已下架";
        }
        return safe(status);
    }

    private static String kpiDesc(String code) {
        if ("TOTAL".equals(code)) {
            return "按视角范围内的成果条数";
        }
        if ("NEW_YEAR".equals(code)) {
            return "生效时间（发布优先，缺失取创建）在本年的条数";
        }
        if ("CAT_CNT".equals(code)) {
            return "涉及的成果类型数";
        }
        if ("ORG_CNT".equals(code)) {
            return "涉及的主承单位数（空值不计）";
        }
        if ("ATT_CNT".equals(code)) {
            return "未删除的附件数";
        }
        if ("PENDING_PUB".equals(code)) {
            return "草稿状态，待人工补全后发布";
        }
        if ("PENDING_FILL".equals(code)) {
            return "编号/名称/年度/负责人/单位存在空缺";
        }
        return "";
    }
}
