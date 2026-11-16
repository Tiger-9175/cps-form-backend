package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.time.LocalDateTime;

/**
 * 质量预警实体
 * 存储数据质量检查触发的预警信息
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
public class QualityAlert extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 预警类型：NULL_RATIO / DUPLICATE / OUTLIER / FRESHNESS / CONSISTENCY */
    private String type;
    /** 严重程度：LOW / MEDIUM / HIGH / CRITICAL */
    private String severity;
    /** 关联的表名 */
    private String tableName;
    /** 关联的字段名 */
    private String columnName;
    /** 预警标题 */
    private String title;
    /** 预警描述 */
    private String description;
    /** 检测值 */
    private String detectedValue;
    /** 阈值 */
    private String threshold;
    /** 确认状态：0-未确认 1-已确认 */
    private Integer acknowledged;
    /** 确认人 */
    private String acknowledgedBy;
    /** 确认时间 */
    private LocalDateTime acknowledgedAt;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDetectedValue() {
        return detectedValue;
    }

    public void setDetectedValue(String detectedValue) {
        this.detectedValue = detectedValue;
    }

    public String getThreshold() {
        return threshold;
    }

    public void setThreshold(String threshold) {
        this.threshold = threshold;
    }

    public Integer getAcknowledged() {
        return acknowledged;
    }

    public void setAcknowledged(Integer acknowledged) {
        this.acknowledged = acknowledged;
    }

    public String getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public void setAcknowledgedBy(String acknowledgedBy) {
        this.acknowledgedBy = acknowledgedBy;
    }

    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }
}
