package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 属性定义 (MDM_ATTRIBUTE_DEF)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmAttributeDef {

    private Long id;
    private Long domainId;
    private String attrCode;
    private String attrName;
    private String attrType;
    private String dataType;
    private Integer length;
    private Integer precision;
    private String isRequired;
    private String isPrimary;
    private Integer sortOrder;
    private String description;
    /** 属性来源：MANUAL=手工维护（默认），META_TABLE=由关联元数据表自动导入 */
    private String sourceType;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getAttrCode() { return attrCode; }
    public void setAttrCode(String attrCode) { this.attrCode = attrCode; }

    public String getAttrName() { return attrName; }
    public void setAttrName(String attrName) { this.attrName = attrName; }

    public String getAttrType() { return attrType; }
    public void setAttrType(String attrType) { this.attrType = attrType; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public Integer getLength() { return length; }
    public void setLength(Integer length) { this.length = length; }

    public Integer getPrecision() { return precision; }
    public void setPrecision(Integer precision) { this.precision = precision; }

    public String getIsRequired() { return isRequired; }
    public void setIsRequired(String isRequired) { this.isRequired = isRequired; }

    public String getIsPrimary() { return isPrimary; }
    public void setIsPrimary(String isPrimary) { this.isPrimary = isPrimary; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "MdmAttributeDef{" +
                "id=" + id +
                ", domainId=" + domainId +
                ", attrCode='" + attrCode + '\'' +
                ", attrName='" + attrName + '\'' +
                ", attrType='" + attrType + '\'' +
                ", dataType='" + dataType + '\'' +
                ", length=" + length +
                ", precision=" + precision +
                ", isRequired='" + isRequired + '\'' +
                ", isPrimary='" + isPrimary + '\'' +
                ", sortOrder=" + sortOrder +
                ", description='" + description + '\'' +
                ", sourceType='" + sourceType + '\'' +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                '}';
    }
}
