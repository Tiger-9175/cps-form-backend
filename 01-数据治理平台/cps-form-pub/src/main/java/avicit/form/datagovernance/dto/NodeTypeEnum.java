package avicit.form.datagovernance.dto;

/**
 * 数据架构节点类型枚举（DCMM 分层术语）
 *
 * <p>对应方案"业务域双轨覆盖"的节点层级：</p>
 * <ul>
 *   <li>DOMAIN - 主题域分组（L1，顶层统一锚点）</li>
 *   <li>FLOW_GROUP - 业务域（L2，流程化轨道）</li>
 *   <li>FLOW - 业务过程（L3，流程化轨道，叶子）</li>
 *   <li>SUBJECT - 主题域（L2，非流程化轨道）</li>
 *   <li>TOPIC - 业务对象（L3，非流程化轨道）</li>
 *   <li>ENTITY - 逻辑数据实体（L4，非流程化轨道，叶子节点，可挂表）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public enum NodeTypeEnum {

    /**
     * 主题域分组（L1，顶层锚点，所有轨道的根）。
     *
     * <p>2026-11-13 按 DCMM 数据架构分层术语调整：原显示名「业务域」与平台
     * 菜单的「数据架构」叫法冲突，且不符合 DCMM 的 L1 命名规范。</p>
     */
    DOMAIN("DOMAIN", "主题域分组", 1),

    /** 业务域（L2，流程化轨道第二层） */
    FLOW_GROUP("FLOW_GROUP", "业务域", 2),
    /** 业务过程（L3，流程化轨道第三层，叶子节点，可挂表） */
    FLOW("FLOW", "业务过程", 3),

    /** 主题域（L2，非流程化轨道第二层） */
    SUBJECT("SUBJECT", "主题域", 2),
    /** 业务对象（L3，非流程化轨道第三层） */
    TOPIC("TOPIC", "业务对象", 3),
    /** 逻辑数据实体（L4，非流程化轨道第四层，叶子节点，可挂表） */
    ENTITY("ENTITY", "逻辑数据实体", 4);

    private final String code;
    private final String displayName;
    private final int level;

    NodeTypeEnum(String code, String displayName, int level) {
        this.code = code;
        this.displayName = displayName;
        this.level = level;
    }

    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }
    public int getLevel() { return level; }

    /**
     * 判断当前节点类型下允许的子节点类型
     *
     * @param parentType 父节点类型（null 表示根级）
     * @return 允许的子节点类型数组
     */
    public static NodeTypeEnum[] getAllowedChildren(NodeTypeEnum parentType) {
        if (parentType == null) {
            return new NodeTypeEnum[]{ DOMAIN };
        }
        switch (parentType) {
            case DOMAIN:
                return new NodeTypeEnum[]{ FLOW_GROUP, SUBJECT };
            case FLOW_GROUP:
                return new NodeTypeEnum[]{ FLOW };
            case FLOW:
                return new NodeTypeEnum[]{};
            case SUBJECT:
                return new NodeTypeEnum[]{ TOPIC };
            case TOPIC:
                return new NodeTypeEnum[]{ ENTITY };
            case ENTITY:
                return new NodeTypeEnum[]{};
            default:
                return new NodeTypeEnum[]{};
        }
    }

    /**
     * 判断当前节点类型是否为叶子节点（不允许再建子节点）
     */
    public boolean isLeaf() {
        return this == ENTITY || this == FLOW;
    }

    /**
     * 判断当前节点类型是否允许挂表（只有叶子节点可以）
     */
    public boolean canBindTable() {
        return this == ENTITY || this == FLOW;
    }

    public static NodeTypeEnum fromCode(String code) {
        if (code == null) return null;
        for (NodeTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }
}
