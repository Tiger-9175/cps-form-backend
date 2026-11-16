package avicit.form.datagovernance.entity;

/**
 * 数仓分层流向规则实体 (WAREHOUSE_FLOW_RULE)
 *
 * <p>定义分层间的数据流向规则（ALLOW/REVIEW/DENY），
 * 供流向校验引擎判断 ETL 任务的源表→目标表流向是否合法。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class WarehouseFlowRule {

    private Long id;
    /** 源表分层 */
    private String sourceLayer;
    /** 目标表分层 */
    private String targetLayer;
    /** 规则类型：ALLOW允许/REVIEW需评审/DENY禁止 */
    private String ruleType;
    /** 规则描述 */
    private String description;
    /** 是否启用（1是/0否） */
    private Integer enabled;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSourceLayer() { return sourceLayer; }
    public void setSourceLayer(String sourceLayer) { this.sourceLayer = sourceLayer; }

    public String getTargetLayer() { return targetLayer; }
    public void setTargetLayer(String targetLayer) { this.targetLayer = targetLayer; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
