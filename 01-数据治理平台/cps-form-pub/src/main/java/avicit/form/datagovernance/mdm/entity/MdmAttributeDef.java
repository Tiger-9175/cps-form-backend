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

    // ===== 2026-11-23 补齐：表有列但实体缺失的映射 =====
    /** 枚举可选值（逗号分隔，DATA_TYPE=ENUM 时使用） */
    private String enumValues;
    /** 是否唯一：1 是 / 0 否 */
    private Integer isUnique;
    /** 是否必填：1 是 / 0 否 */
    private Integer isMandatory;
    /** 是否主键属性：1 是 / 0 否 */
    private Integer isKeyAttr;
    /** 默认值 */
    private String defaultValue;
    /** 录入提示文案 */
    private String placeholder;
    /** 是否在表单中显示：1 显示 / 0 隐藏 */
    private Integer isVisible;
    /** 是否允许手工编辑：1 可编辑 / 0 只读 */
    private Integer isEditable;
    /** 校验规则（JSON：type/pattern/min/max） */
    private String validationRule;
    /** 校验失败提示 */
    private String validationMsg;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;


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

    public String getEnumValues() { return enumValues; }
    public void setEnumValues(String enumValues) { this.enumValues = enumValues; }

    public Integer getIsUnique() { return isUnique; }
    public void setIsUnique(Integer isUnique) { this.isUnique = isUnique; }

    public Integer getIsMandatory() { return isMandatory; }
    public void setIsMandatory(Integer isMandatory) { this.isMandatory = isMandatory; }

    public Integer getIsKeyAttr() { return isKeyAttr; }
    public void setIsKeyAttr(Integer isKeyAttr) { this.isKeyAttr = isKeyAttr; }

    public String getDefaultValue() { return defaultValue; }
    public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

    public String getPlaceholder() { return placeholder; }
    public void setPlaceholder(String placeholder) { this.placeholder = placeholder; }

    public Integer getIsVisible() { return isVisible; }
    public void setIsVisible(Integer isVisible) { this.isVisible = isVisible; }

    public Integer getIsEditable() { return isEditable; }
    public void setIsEditable(Integer isEditable) { this.isEditable = isEditable; }

    public String getValidationRule() { return validationRule; }
    public void setValidationRule(String validationRule) { this.validationRule = validationRule; }

    public String getValidationMsg() { return validationMsg; }
    public void setValidationMsg(String validationMsg) { this.validationMsg = validationMsg; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
}
