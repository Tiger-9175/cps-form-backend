package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 异常告警规则实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class AnomalyAlertRule extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 规则名称 */
    private String ruleName;
    /** 事件类型 */
    private String eventType;
    /** 偏离阈值 */
    private Double deviationThreshold;
    /** 风险权重 */
    private Double riskWeight;
    /** 通知渠道 */
    private String notifyChannels;
    /** 状态 */
    private String status;
    /** 描述 */
    private String description;

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public Double getDeviationThreshold() { return deviationThreshold; }
    public void setDeviationThreshold(Double deviationThreshold) { this.deviationThreshold = deviationThreshold; }

    public Double getRiskWeight() { return riskWeight; }
    public void setRiskWeight(Double riskWeight) { this.riskWeight = riskWeight; }

    public String getNotifyChannels() { return notifyChannels; }
    public void setNotifyChannels(String notifyChannels) { this.notifyChannels = notifyChannels; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
