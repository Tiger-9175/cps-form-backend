package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 列级访问策略实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class ColumnAccessPolicy extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表名 */
    private String tableName;
    /** 列名 */
    private String columnName;
    /** 访问级别 */
    private String accessLevel;
    /** 角色编码 */
    private String roleCode;
    /** 状态 */
    private String status;
    /** 描述 */
    private String description;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getAccessLevel() { return accessLevel; }
    public void setAccessLevel(String accessLevel) { this.accessLevel = accessLevel; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
