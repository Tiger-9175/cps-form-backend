package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 敏感数据发现结果实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class SensitiveDiscoveryResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 任务ID */
    private Long taskId;
    /** 表名 */
    private String tableName;
    /** 列名 */
    private String columnName;
    /** 敏感类型 */
    private String sensitiveType;
    /** 置信度 */
    private Double confidence;
    /** 样本数据 */
    private String sampleData;
    /** 匹配规则 */
    private String matchRule;
    /** 状态 */
    private String status;
    /** 确认类型 */
    private String confirmedType;
    /** 创建时间 */
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getSensitiveType() { return sensitiveType; }
    public void setSensitiveType(String sensitiveType) { this.sensitiveType = sensitiveType; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getSampleData() { return sampleData; }
    public void setSampleData(String sampleData) { this.sampleData = sampleData; }

    public String getMatchRule() { return matchRule; }
    public void setMatchRule(String matchRule) { this.matchRule = matchRule; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getConfirmedType() { return confirmedType; }
    public void setConfirmedType(String confirmedType) { this.confirmedType = confirmedType; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
