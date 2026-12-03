package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 字段映射 (MDM_FIELD_MAPPING)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmFieldMapping {

    private Long id;
    private Long sourceViewId;
    private String sourceField;
    private Long attrId;
    private String attrCode;
    private Integer isKeyField;
    private String transformExpr;
    private Integer sortOrder;
    private String createTime;
    private String updateTime;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSourceViewId() { return sourceViewId; }
    public void setSourceViewId(Long sourceViewId) { this.sourceViewId = sourceViewId; }

    public String getSourceField() { return sourceField; }
    public void setSourceField(String sourceField) { this.sourceField = sourceField; }

    public Long getAttrId() { return attrId; }
    public void setAttrId(Long attrId) { this.attrId = attrId; }

    public String getAttrCode() { return attrCode; }
    public void setAttrCode(String attrCode) { this.attrCode = attrCode; }

    public Integer getIsKeyField() { return isKeyField; }
    public void setIsKeyField(Integer isKeyField) { this.isKeyField = isKeyField; }

    public String getTransformExpr() { return transformExpr; }
    public void setTransformExpr(String transformExpr) { this.transformExpr = transformExpr; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "MdmFieldMapping{" +
                "id=" + id +
                ", sourceViewId=" + sourceViewId +
                ", sourceField='" + sourceField + '\'' +
                ", attrId=" + attrId +
                ", attrCode='" + attrCode + '\'' +
                ", isKeyField=" + isKeyField +
                ", transformExpr='" + transformExpr + '\'' +
                ", sortOrder=" + sortOrder +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                '}';
    }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
}
