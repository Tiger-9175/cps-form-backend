package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据标准条目实体 (DATA_STANDARD_ITEM)
 *
 * <p>继承 {@link BaseEntity}，复用主键 id 与审计字段（createTime/updateTime/createBy/updateBy），
 * 本类仅保留业务字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
public class DataStandardItem extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属目录 ID */
    private Long catalogId;
    /** 条目编码（唯一） */
    private String itemCode;
    /** 条目名称 */
    private String itemName;
    /** 标准类型（如 NAMING/TYPE/RANGE/ENUM/REGEX） */
    private String standardType;
    /** 值类型（STRING/NUMBER/DATE/BOOLEAN） */
    private String valueType;
    /** 标准值（单值或表达式） */
    private String standardValue;
    /** 数值下限（值域类型用） */
    private Double minValue;
    /** 数值上限（值域类型用） */
    private Double maxValue;
    /** 枚举值（JSON 数组） */
    private String enumValues;
    /** 正则表达式（正则类型用） */
    private String regexPattern;
    /** 严重程度（必修/建议） */
    private String severity;
    /** 描述说明 */
    private String description;
    /** 示例 */
    private String examples;
    /** 来源文档 ID */
    private Long sourceDocId;
    /** 来源章节 */
    private String sourceSection;
    /** 来源引用原文 */
    private String sourceQuote;
    /** 状态（DRAFT/ACTIVE/DEPRECATED） */
    private String status;
    /** 生效日期 */
    private String effectiveDate;
    /** 失效日期 */
    private String expireDate;
    /** 版本号 */
    private Integer version;

    public Long getCatalogId() { return catalogId; }
    public void setCatalogId(Long catalogId) { this.catalogId = catalogId; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getStandardType() { return standardType; }
    public void setStandardType(String standardType) { this.standardType = standardType; }

    public String getValueType() { return valueType; }
    public void setValueType(String valueType) { this.valueType = valueType; }

    public String getStandardValue() { return standardValue; }
    public void setStandardValue(String standardValue) { this.standardValue = standardValue; }

    public Double getMinValue() { return minValue; }
    public void setMinValue(Double minValue) { this.minValue = minValue; }

    public Double getMaxValue() { return maxValue; }
    public void setMaxValue(Double maxValue) { this.maxValue = maxValue; }

    public String getEnumValues() { return enumValues; }
    public void setEnumValues(String enumValues) { this.enumValues = enumValues; }

    public String getRegexPattern() { return regexPattern; }
    public void setRegexPattern(String regexPattern) { this.regexPattern = regexPattern; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getExamples() { return examples; }
    public void setExamples(String examples) { this.examples = examples; }

    public Long getSourceDocId() { return sourceDocId; }
    public void setSourceDocId(Long sourceDocId) { this.sourceDocId = sourceDocId; }

    public String getSourceSection() { return sourceSection; }
    public void setSourceSection(String sourceSection) { this.sourceSection = sourceSection; }

    public String getSourceQuote() { return sourceQuote; }
    public void setSourceQuote(String sourceQuote) { this.sourceQuote = sourceQuote; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(String effectiveDate) { this.effectiveDate = effectiveDate; }

    public String getExpireDate() { return expireDate; }
    public void setExpireDate(String expireDate) { this.expireDate = expireDate; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
