package avicit.form.chatbi.entity;

import java.util.Date;

/** 阈值告警规则（按用户隔离）。 */
public class ChatBiAlertRule {

    private Long id;
    private String userId;
    private String metricCode;
    private String metricName;
    private String columnName;
    private String operator;
    private Double threshold;
    private String question;
    private String enabled;
    private Date lastTriggerTime;
    private Date createTime;
    private Date updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public Double getThreshold() { return threshold; }
    public void setThreshold(Double threshold) { this.threshold = threshold; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public Date getLastTriggerTime() { return lastTriggerTime; }
    public void setLastTriggerTime(Date lastTriggerTime) { this.lastTriggerTime = lastTriggerTime; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
}
