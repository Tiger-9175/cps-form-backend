package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * ETL 执行日志实体
 *
 * @author datagovernance Team
 */
public class EtlExecutionLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 管道ID */
    private Long pipelineId;
    /** 执行ID */
    private String executionId;
    /** 触发类型 */
    private String triggerType;
    /** 开始时间 */
    private String startTime;
    /** 结束时间 */
    private String endTime;
    /** 耗时（毫秒） */
    private Long durationMs;
    /** 状态 */
    private String status;
    /** 读取记录数 */
    private Long recordsRead;
    /** 写入记录数 */
    private Long recordsWritten;
    /** 失败记录数 */
    private Long recordsFailed;
    /** 门禁结果：PASS/WARN/BLOCK/SKIP/NONE(未配置目标表) */
    private String gateStatus;
    /** 门禁汇总描述 */
    private String gateSummary;
    /** 错误信息 */
    private String errorMsg;
    /** 详细日志 */
    private String detailLog;
    /** 创建时间 */
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPipelineId() { return pipelineId; }
    public void setPipelineId(Long pipelineId) { this.pipelineId = pipelineId; }

    public String getExecutionId() { return executionId; }
    public void setExecutionId(String executionId) { this.executionId = executionId; }

    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getRecordsRead() { return recordsRead; }
    public void setRecordsRead(Long recordsRead) { this.recordsRead = recordsRead; }

    public Long getRecordsWritten() { return recordsWritten; }
    public void setRecordsWritten(Long recordsWritten) { this.recordsWritten = recordsWritten; }

    public Long getRecordsFailed() { return recordsFailed; }
    public void setRecordsFailed(Long recordsFailed) { this.recordsFailed = recordsFailed; }

    public String getGateStatus() { return gateStatus; }
    public void setGateStatus(String gateStatus) { this.gateStatus = gateStatus; }

    public String getGateSummary() { return gateSummary; }
    public void setGateSummary(String gateSummary) { this.gateSummary = gateSummary; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public String getDetailLog() { return detailLog; }
    public void setDetailLog(String detailLog) { this.detailLog = detailLog; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
