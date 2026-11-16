package avicit.form.datagovernance.common;

/**
 * 数据标准类型统一枚举（STANDARD_TYPE 唯一权威源）
 *
 * <p>此前 STANDARD_TYPE 在前端（TYPE_LABELS）、后端校验（VALID_STANDARD_TYPE）、
 * 检查引擎（switch case）、仪表盘（typeNames）以及实体注释中各自维护、互不一致，
 * 导致落标检查出现死代码（ENUM/RULE/RANGE/CODE）与空转（其余类型走 default）。
 * 本枚举收敛全部取值，与数据库检查约束 CK_STD_ITEM_TYPE 保持一致，共 11 种：</p>
 *
 * <pre>
 * NAMING / FORMAT / LENGTH / DOMAIN / NULLABLE / UNIQUE /
 * DEFAULT / PRECISION / RELATION / BUSINESS / CUSTOM
 * </pre>
 *
 * <p>每种类型标注检查对象分类（{@link CheckTarget}）：</p>
 * <ul>
 *   <li>{@link CheckTarget#METADATA} —— 检查列定义/数据字典（列名、数据类型、可空性、默认值、精度、外键）</li>
 *   <li>{@link CheckTarget#DATA} —— 检查列内实际数据值（格式、长度、枚举、唯一性、自定义规则）</li>
 *   <li>{@link CheckTarget#MANUAL} —— 无法自动检查，需人工核对（业务含义）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-08-17
 */
public enum StandardType {

    /** 命名规范：列名是否符合命名约定 */
    NAMING("NAMING", "命名规范", CheckTarget.METADATA),
    /** 格式约束：列数据类型与数据格式 */
    FORMAT("FORMAT", "格式约束", CheckTarget.DATA),
    /** 长度约束：数据长度范围 */
    LENGTH("LENGTH", "长度约束", CheckTarget.DATA),
    /** 值域约束：枚举值域或数值范围 */
    DOMAIN("DOMAIN", "值域约束", CheckTarget.DATA),
    /** 空值约束：列是否允许为空 */
    NULLABLE("NULLABLE", "空值约束", CheckTarget.METADATA),
    /** 唯一性：列值是否唯一 */
    UNIQUE("UNIQUE", "唯一性", CheckTarget.DATA),
    /** 默认值：列默认值定义 */
    DEFAULT("DEFAULT", "默认值", CheckTarget.METADATA),
    /** 精度约束：数值精度与小数位 */
    PRECISION("PRECISION", "精度约束", CheckTarget.METADATA),
    /** 外键/引用：列是否配置外键约束 */
    RELATION("RELATION", "外键/引用", CheckTarget.METADATA),
    /** 业务含义：人工核对，不做自动检查 */
    BUSINESS("BUSINESS", "业务含义", CheckTarget.MANUAL),
    /** 自定义规则：基于正则或 SQL 的自定义校验 */
    CUSTOM("CUSTOM", "自定义规则", CheckTarget.DATA);

    /** 检查对象分类：字段定义（数据字典）/ 实际数据值 / 人工核对 */
    public enum CheckTarget {
        /** 检查列定义（数据字典） */
        METADATA,
        /** 检查列内实际数据值 */
        DATA,
        /** 需人工核对 */
        MANUAL
    }

    private final String code;
    private final String label;
    private final CheckTarget checkTarget;

    StandardType(String code, String label, CheckTarget checkTarget) {
        this.code = code;
        this.label = label;
        this.checkTarget = checkTarget;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    public CheckTarget getCheckTarget() {
        return checkTarget;
    }

    /**
     * 按类型码解析枚举（忽略大小写）。
     *
     * @param code 类型码，如 {@code "FORMAT"}；可为 null
     * @return 匹配的枚举，未匹配或入参为空时返回 null
     */
    public static StandardType fromCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return null;
        }
        for (StandardType t : values()) {
            if (t.code.equalsIgnoreCase(code.trim())) {
                return t;
            }
        }
        return null;
    }

    /**
     * 判断类型码是否合法。
     *
     * @param code 类型码
     * @return 合法返回 true，否则 false
     */
    public static boolean isValid(String code) {
        return fromCode(code) != null;
    }

    /**
     * 取类型中文名，未知类型返回原码（用于仪表盘/列表展示兜底）。
     *
     * @param code 类型码
     * @return 中文名或原码
     */
    public static String labelOf(String code) {
        StandardType t = fromCode(code);
        return t != null ? t.getLabel() : code;
    }
}
