package avicit.form.datagovernance.common;

/**
 * 质量问题类型字典：类型编码 → 中文展示名 / 图表颜色。
 *
 * <p><b>唯一事实来源</b>。以下两处共用本类，新增检查类型时只需在此登记一次：</p>
 * <ul>
 *   <li>质量问题页 —— {@code QualityIssueServiceImpl#getIssueTypeText}</li>
 *   <li>仪表盘问题分布饼图 —— {@code SchemaStatService#getIssueDistribution}</li>
 * </ul>
 *
 * <p>历史问题：仪表盘曾在 {@code SchemaMonitorMapper.getIssueDistribution} 的 SQL 里
 * <b>另抄了一份 CASE</b>（仅映射 5 种类型），新增类型全部落到 ELSE，
 * 导致饼图显示英文代码、颜色统一灰色。该 SQL 副本已移除，统一走本类。</p>
 *
 * <p>前端另有 {@code utils/status-visual.js} 做同样映射（渲染 tag 与文字），
 * 新增类型时需同步登记（属已知的前后端双份字典，见技能文档）。</p>
 *
 * @author datagovernance Team
 */
public final class QualityIssueTypeDict {

    /** 未登记类型的中性灰（图表颜色） */
    private static final String NEUTRAL_COLOR = "#8c8c8c";

    private QualityIssueTypeDict() {
    }

    /**
     * 类型编码 → 中文展示名。未登记的类型原样返回编码，便于暴露缺口（不静默成「未知」）。
     *
     * @param type 类型编码（大小写不敏感）
     * @return 中文展示名；入参为空时返回「未知」
     */
    public static String text(String type) {
        if (type == null) {
            return "未知";
        }
        String t = type.trim().toUpperCase();
        if (t.isEmpty()) {
            return "未知";
        }
        switch (t) {
            case "MISSING_FOREIGN_KEY":
            case "MISSING_FK":
                return "缺少外键";
            case "ORPHAN_TABLE":
                return "孤立表";
            case "NAMING_CONVENTION":
                return "命名违规";
            case "TYPE_MISMATCH":
                return "类型不匹配";
            case "MISSING_INDEX":
                return "缺少索引";
            case "MISSING_PRIMARY_KEY":
                return "缺少主键";
            case "MISSING_COMMENT":
                return "缺少注释";
            case "NULL_RATE":
                return "空值率";
            case "DUPLICATE_RATE":
                return "重复率";
            case "VALUE_RANGE":
                return "值域检查";
            case "ROW_COUNT":
                return "行数检查";
            case "FORMAT":
                return "格式不符";
            case "VOLUME_ANOMALY":
                return "量级突变";
            case "DISTRIBUTION_DRIFT":
                return "分布漂移";
            case "CUSTOM_SQL":
                return "自定义SQL";
            default:
                return type;
        }
    }

    /**
     * 类型编码 → 图表颜色（ECharts itemStyle.color）。
     * 未登记的类型返回中性灰，保证图表始终可渲染。
     *
     * @param type 类型编码（大小写不敏感）
     * @return 十六进制颜色
     */
    public static String color(String type) {
        if (type == null) {
            return NEUTRAL_COLOR;
        }
        switch (type.trim().toUpperCase()) {
            case "MISSING_FOREIGN_KEY":
            case "MISSING_FK":
                return "#ff4d4f";
            case "ORPHAN_TABLE":
                return "#722ed1";
            case "NAMING_CONVENTION":
                return "#faad14";
            case "TYPE_MISMATCH":
                return "#fa8c16";
            case "MISSING_INDEX":
                return "#8c8c8c";
            case "MISSING_PRIMARY_KEY":
                return "#eb2f96";
            case "MISSING_COMMENT":
                return "#13c2c2";
            case "NULL_RATE":
                return "#a0d911";
            case "DUPLICATE_RATE":
                return "#fa541c";
            case "VALUE_RANGE":
                return "#2f54eb";
            case "ROW_COUNT":
                return "#1890ff";
            case "FORMAT":
                return "#52c41a";
            case "VOLUME_ANOMALY":
                return "#f5222d";
            case "DISTRIBUTION_DRIFT":
                return "#d46b08";
            case "CUSTOM_SQL":
                return "#8c8c8c";
            default:
                return NEUTRAL_COLOR;
        }
    }
}
