package avicit.form.datagovernance.dto;

/**
 * 业务域轨道类型枚举
 *
 * <p>对应方案"业务域双轨覆盖"的两条轨道：</p>
 * <ul>
 *   <li>PROCESS - 流程化轨道：业务域 → 流程组 → 流程 → 数据</li>
 *   <li>SUBJECT - 非流程化轨道：业务域 → 主题域 → 数据主题 → 数据实体</li>
 * </ul>
 *
 * <p>顶层业务域（DOMAIN）的 trackType 为 UNDEFINED，因为它是两条轨道的共同锚点。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public enum TrackTypeEnum {

    /** 未指定（仅用于顶层业务域 DOMAIN） */
    UNDEFINED("UNDEFINED", "未指定"),

    /** 流程化轨道：可流程化业务数据 */
    PROCESS("PROCESS", "流程化轨道"),

    /** 非流程化轨道：主数据、参考数据、分析数据、日志等 */
    SUBJECT("SUBJECT", "非流程化轨道");

    private final String code;
    private final String displayName;

    TrackTypeEnum(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }

    public static TrackTypeEnum fromCode(String code) {
        if (code == null) return null;
        for (TrackTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }
}
