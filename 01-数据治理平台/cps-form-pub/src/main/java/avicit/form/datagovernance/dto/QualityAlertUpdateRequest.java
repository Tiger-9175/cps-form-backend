package avicit.form.datagovernance.dto;

/**
 * 质量预警 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class QualityAlertUpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 规则ID */
    private Long ruleId;

    /** 类型:NULL_RATIO/DUPLICATE/OUTLIER/FRESHNESS/CONSISTENCY */
    private String type;

    /** 严重级别:HIGH/CRITICAL/MEDIUM/LOW */
    private String severity;

    /** 表名 */
    private String tableName;

    /** 字段名 */
    private String columnName;

    /** 标题 */
    private String title;

    /** 描述 */
    private String description;

    /** 检测值 */
    private String detectedValue;

    /** 阈值 */
    private String threshold;

    /** 已确认:0/1 */
    private Integer acknowledged;

    /** 确认人 */
    private String acknowledgedBy;

    /** 确认时间 */
    private String acknowledgedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDetectedValue() { return detectedValue; }
    public void setDetectedValue(String detectedValue) { this.detectedValue = detectedValue; }

    public String getThreshold() { return threshold; }
    public void setThreshold(String threshold) { this.threshold = threshold; }

    public Integer getAcknowledged() { return acknowledged; }
    public void setAcknowledged(Integer acknowledged) { this.acknowledged = acknowledged; }

    public String getAcknowledgedBy() { return acknowledgedBy; }
    public void setAcknowledgedBy(String acknowledgedBy) { this.acknowledgedBy = acknowledgedBy; }

    public String getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(String acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }

}