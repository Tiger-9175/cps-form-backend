package avicit.form.datagovernance.dto;

/**
 * 预警规则 - 响应 DTO
 *
 * <p>包含所有字段（含 id/createTime/updateTime/createBy/updateBy）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AlertRuleResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 规则名 */
    private String name;

    /** 规则类型:QUALITY/SECURITY/PERFORMANCE/GOVERNANCE */
    private String ruleType;

    /** 严重级别:HIGH/MEDIUM/LOW/CRITICAL */
    private String severity;

    /** 条件JSON */
    private String conditionJson;

    /** 启用:1/0 */
    private Integer enabled;

    /** 通知渠道 */
    private String notifyChannels;

    /** 描述 */
    private String description;

    /** 最后触发时间 */
    private String lastTriggerTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getConditionJson() { return conditionJson; }
    public void setConditionJson(String conditionJson) { this.conditionJson = conditionJson; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getNotifyChannels() { return notifyChannels; }
    public void setNotifyChannels(String notifyChannels) { this.notifyChannels = notifyChannels; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLastTriggerTime() { return lastTriggerTime; }
    public void setLastTriggerTime(String lastTriggerTime) { this.lastTriggerTime = lastTriggerTime; }

}