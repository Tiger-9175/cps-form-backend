package avicit.form.datagovernance.entity;

/**
 * 数仓分层质量门禁规则实体 (WAREHOUSE_QUALITY_RULE)
 *
 * <p>按分层（ODS/DWD/DWS/DIM/ADS）配置质量校验规则，
 * 强规则(STRONG)不通过时阻断下游调度，弱规则(WEAK)仅告警通知。
 * RULE_SQL 中可用 ${TABLE_NAME} 占位符，执行时替换为实际表名。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class WarehouseQualityRule {

    private Long id;
    /** 规则名称 */
    private String ruleName;
    /** 适用分层（ODS/DWD/DWS/DIM/ADS） */
    private String layerCode;
    /** 校验维度：完整性/唯一性/准确性/一致性/波动性/时效性 */
    private String ruleDimension;
    /** 规则强度：STRONG(阻断)/WEAK(告警) */
    private String ruleSeverity;
    /** 校验SQL模板，返回数值型结果与阈值比较，可用 ${TABLE_NAME} 占位符 */
    private String ruleSql;
    /** 比较运算符：GT(>)/GE(>=)/LT(<)/LE(<=)/EQ(=)/NE(!=) */
    private String ruleOperator;
    /** 阈值 */
    private String ruleThreshold;
    /** 规则描述 */
    private String description;
    /** 是否启用（1是/0否） */
    private Integer enabled;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getLayerCode() { return layerCode; }
    public void setLayerCode(String layerCode) { this.layerCode = layerCode; }

    public String getRuleDimension() { return ruleDimension; }
    public void setRuleDimension(String ruleDimension) { this.ruleDimension = ruleDimension; }

    public String getRuleSeverity() { return ruleSeverity; }
    public void setRuleSeverity(String ruleSeverity) { this.ruleSeverity = ruleSeverity; }

    public String getRuleSql() { return ruleSql; }
    public void setRuleSql(String ruleSql) { this.ruleSql = ruleSql; }

    public String getRuleOperator() { return ruleOperator; }
    public void setRuleOperator(String ruleOperator) { this.ruleOperator = ruleOperator; }

    public String getRuleThreshold() { return ruleThreshold; }
    public void setRuleThreshold(String ruleThreshold) { this.ruleThreshold = ruleThreshold; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
