package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 预警规则实体
 * 定义数据质量和安全预警的触发条件、通知渠道等
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p>字段映射与权威 DDL（00-init-all.sql）严格对齐，2026-07-29 P0 修复：
 * DDL 中 ALERT_RULE 表的规则名列是 RULE_NAME（Mapper 通过别名 "name" 映射到本类 name 字段，前端契约不变）；
 * DDL 中无 LAST_TRIGGER_TIME 列（仅 49-generated-tables.sql 中存在），lastTriggerTime 字段标注 @Deprecated；
 * DDL 中创建人列是 CREATE_USER（Mapper 通过别名 "createBy" 映射到 BaseEntity.createBy）；
 * DDL 中无 UPDATE_BY 列，BaseEntity.updateBy 查询时不填充。</p>
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
public class AlertRule extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 规则名称（DDL 列：RULE_NAME） */
    private String name;
    /** 规则类型：QUALITY / SECURITY / GOVERNANCE / PERFORMANCE（DDL 列：RULE_TYPE） */
    private String ruleType;
    /** 严重级别：CRITICAL / HIGH / MEDIUM / LOW（DDL 列：SEVERITY） */
    private String severity;
    /** 条件配置（JSON：metric, operator, threshold）（DDL 列：CONDITION_JSON） */
    private String conditionJson;
    /** 规则描述（DDL 列：DESCRIPTION） */
    private String description;
    /** 是否启用（1/0）（DDL 列：ENABLED） */
    private Integer enabled;
    /** 通知渠道（逗号分隔：WEB / EMAIL / WECHAT）（DDL 列：NOTIFY_CHANNELS） */
    private String notifyChannels;
    /** @deprecated DDL 无 LAST_TRIGGER_TIME 列，查询时不会被填充 */
    @Deprecated
    private String lastTriggerTime;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getConditionJson() { return conditionJson; }
    public void setConditionJson(String conditionJson) { this.conditionJson = conditionJson; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getNotifyChannels() { return notifyChannels; }
    public void setNotifyChannels(String notifyChannels) { this.notifyChannels = notifyChannels; }

    /** @deprecated DDL 无 LAST_TRIGGER_TIME 列，查询时不会被填充 */
    @Deprecated
    public String getLastTriggerTime() { return lastTriggerTime; }
    @Deprecated
    public void setLastTriggerTime(String lastTriggerTime) { this.lastTriggerTime = lastTriggerTime; }
}
