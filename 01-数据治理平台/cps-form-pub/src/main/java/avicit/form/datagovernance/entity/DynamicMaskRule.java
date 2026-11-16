package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 动态脱敏规则实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class DynamicMaskRule extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表名 */
    private String tableName;
    /** 列名 */
    private String columnName;
    /** 脱敏类型 */
    private String maskType;
    /** 脱敏模式 */
    private String maskPattern;
    /** 角色编码 */
    private String roleCode;
    /** 优先级 */
    private Integer priority;
    /** 状态 */
    private String status;
    /** 描述 */
    private String description;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getMaskType() { return maskType; }
    public void setMaskType(String maskType) { this.maskType = maskType; }

    public String getMaskPattern() { return maskPattern; }
    public void setMaskPattern(String maskPattern) { this.maskPattern = maskPattern; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
