package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 行级访问策略实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class RowAccessPolicy extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表名 */
    private String tableName;
    /** 策略名称 */
    private String policyName;
    /** 过滤条件 */
    private String filterCondition;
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

    public String getPolicyName() { return policyName; }
    public void setPolicyName(String policyName) { this.policyName = policyName; }

    public String getFilterCondition() { return filterCondition; }
    public void setFilterCondition(String filterCondition) { this.filterCondition = filterCondition; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
