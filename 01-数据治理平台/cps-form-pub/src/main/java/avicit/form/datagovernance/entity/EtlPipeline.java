package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * ETL 管道实体
 *
 * @author datagovernance Team
 */
public class EtlPipeline extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 管道名称 */
    private String pipelineName;
    /** 管道类型 */
    private String pipelineType;
    /** Cron 表达式 */
    private String cronExpression;
    /** 数据源配置 */
    private String sourceConfig;
    /** 目标配置 */
    private String targetConfig;
    /** 任务配置 */
    private String tasksConfig;
    /** 重试次数 */
    private Integer retryTimes;
    /** 超时秒数 */
    private Integer timeoutSeconds;
    /** 状态 */
    private String status;
    /** 最后运行时间 */
    private String lastRunTime;
    /** 最后运行状态 */
    private String lastRunStatus;
    /** 目标物理表名（质量门禁按此表检查） */
    private String targetTable;
    /** 描述 */
    private String description;

    public String getPipelineName() { return pipelineName; }
    public void setPipelineName(String pipelineName) { this.pipelineName = pipelineName; }

    public String getPipelineType() { return pipelineType; }
    public void setPipelineType(String pipelineType) { this.pipelineType = pipelineType; }

    public String getCronExpression() { return cronExpression; }
    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }

    public String getSourceConfig() { return sourceConfig; }
    public void setSourceConfig(String sourceConfig) { this.sourceConfig = sourceConfig; }

    public String getTargetConfig() { return targetConfig; }
    public void setTargetConfig(String targetConfig) { this.targetConfig = targetConfig; }

    public String getTasksConfig() { return tasksConfig; }
    public void setTasksConfig(String tasksConfig) { this.tasksConfig = tasksConfig; }

    public Integer getRetryTimes() { return retryTimes; }
    public void setRetryTimes(Integer retryTimes) { this.retryTimes = retryTimes; }

    public Integer getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(Integer timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLastRunTime() { return lastRunTime; }
    public void setLastRunTime(String lastRunTime) { this.lastRunTime = lastRunTime; }

    public String getLastRunStatus() { return lastRunStatus; }
    public void setLastRunStatus(String lastRunStatus) { this.lastRunStatus = lastRunStatus; }

    public String getTargetTable() { return targetTable; }
    public void setTargetTable(String targetTable) { this.targetTable = targetTable; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
