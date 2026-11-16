package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 动态脱敏日志实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class DynamicMaskLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 规则ID */
    private Long ruleId;
    /** 表名 */
    private String tableName;
    /** 列名 */
    private String columnName;
    /** 脱敏类型 */
    private String maskType;
    /** 原始值 */
    private String originalValue;
    /** 脱敏后值 */
    private String maskedValue;
    /** 用户ID */
    private String userId;
    /** 角色编码 */
    private String roleCode;
    /** 访问时间 */
    private String accessTime;

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getMaskType() { return maskType; }
    public void setMaskType(String maskType) { this.maskType = maskType; }

    public String getOriginalValue() { return originalValue; }
    public void setOriginalValue(String originalValue) { this.originalValue = originalValue; }

    public String getMaskedValue() { return maskedValue; }
    public void setMaskedValue(String maskedValue) { this.maskedValue = maskedValue; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public String getAccessTime() { return accessTime; }
    public void setAccessTime(String accessTime) { this.accessTime = accessTime; }
}
