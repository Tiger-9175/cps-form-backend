package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 异常事件实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class AnomalyEvent extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private String userId;
    /** 事件类型 */
    private String eventType;
    /** 严重程度 */
    private String severity;
    /** 风险评分 */
    private Double riskScore;
    /** 详情 */
    private String detail;
    /** 基线ID */
    private Long baselineId;
    /** 偏离率 */
    private Double deviationRate;
    /** 检测时间 */
    private String detectTime;
    /** 状态 */
    private String status;
    /** 处理人 */
    private String handleBy;
    /** 处理时间 */
    private String handleTime;
    /** 处理结果 */
    private String handleResult;

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public Double getRiskScore() { return riskScore; }
    public void setRiskScore(Double riskScore) { this.riskScore = riskScore; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    public Long getBaselineId() { return baselineId; }
    public void setBaselineId(Long baselineId) { this.baselineId = baselineId; }

    public Double getDeviationRate() { return deviationRate; }
    public void setDeviationRate(Double deviationRate) { this.deviationRate = deviationRate; }

    public String getDetectTime() { return detectTime; }
    public void setDetectTime(String detectTime) { this.detectTime = detectTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getHandleBy() { return handleBy; }
    public void setHandleBy(String handleBy) { this.handleBy = handleBy; }

    public String getHandleTime() { return handleTime; }
    public void setHandleTime(String handleTime) { this.handleTime = handleTime; }

    public String getHandleResult() { return handleResult; }
    public void setHandleResult(String handleResult) { this.handleResult = handleResult; }
}
