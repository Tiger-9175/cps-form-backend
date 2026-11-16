package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据水印实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class DataWatermark extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表名 */
    private String tableName;
    /** 列名 */
    private String columnName;
    /** 水印类型 */
    private String watermarkType;
    /** 水印内容 */
    private String watermarkContent;
    /** 用户ID */
    private String userId;
    /** 角色编码 */
    private String roleCode;
    /** 过期天数 */
    private Integer expireDays;
    /** 状态 */
    private String status;
    /** 描述 */
    private String description;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getWatermarkType() { return watermarkType; }
    public void setWatermarkType(String watermarkType) { this.watermarkType = watermarkType; }

    public String getWatermarkContent() { return watermarkContent; }
    public void setWatermarkContent(String watermarkContent) { this.watermarkContent = watermarkContent; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public Integer getExpireDays() { return expireDays; }
    public void setExpireDays(Integer expireDays) { this.expireDays = expireDays; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
