package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 标准条目 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段（不含 createTime/updateTime/createBy/updateBy 审计字段）。</p>
 *
 * <p>字段与 {@link avicit.form.datagovernance.entity.DataStandardItem} 业务字段对齐，
 * 用于 PUT /api/form/standard-item/{id} 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataStandardItemUpdateRequest {

    /** 主键 ID（由 path 提供，DTO 中保留以便统一处理） */
    private Long id;
    /** 所属目录 ID */
    private Long catalogId;
    /** 条目编码（唯一） */
    private String itemCode;
    /** 条目名称 */
    @NotNull
    private String itemName;
    /** 标准类型 */
    private String standardType;
    /** 值类型 */
    private String valueType;
    /** 标准值 */
    private String standardValue;
    /** 数值下限 */
    private Double minValue;
    /** 数值上限 */
    private Double maxValue;
    /** 枚举值 */
    private String enumValues;
    /** 正则表达式 */
    private String regexPattern;
    /** 严重程度 */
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
    /** 状态 */
    private String status;
    /** 生效日期 */
    private String effectiveDate;
    /** 失效日期 */
    private String expireDate;
    /** 版本号 */
    private Integer version;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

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
