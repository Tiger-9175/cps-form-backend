package avicit.form.datagovernance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * 质量检查规则实体 (QUALITY_CHECK_RULE)
 *
 * @author datagovernance Team
 */
public class QualityRule {

    private Long id;
    private String ruleName;
    private String ruleType;
    private String description;
    private String checkLogicDesc;
    private String tablespaceFilter;
    private String tableFilter;
    private String columnPattern;
    private String severity;
    private String enabled;
    private String createTime;
    private String updateTime;

    private String customSql;
    private String thresholdConfig;

    /** 规则来源：MANUAL（手工）/ DERIVED（从数据元派生）/ WAREHOUSE（数仓分层），P0-2 */
    private String sourceType;
    /** 来源对象ID：sourceType=DERIVED 时为 DG_DATA_ELEMENT.ID，用于幂等与溯源 */
    private Long sourceRefId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCheckLogicDesc() { return checkLogicDesc; }
    public void setCheckLogicDesc(String checkLogicDesc) { this.checkLogicDesc = checkLogicDesc; }

    public String getTablespaceFilter() { return tablespaceFilter; }
    public void setTablespaceFilter(String tablespaceFilter) { this.tablespaceFilter = tablespaceFilter; }

    public String getTableFilter() { return tableFilter; }
    public void setTableFilter(String tableFilter) { this.tableFilter = tableFilter; }

    public String getColumnPattern() { return columnPattern; }
    public void setColumnPattern(String columnPattern) { this.columnPattern = columnPattern; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCustomSql() { return customSql; }
    public void setCustomSql(String customSql) { this.customSql = customSql; }

    public String getThresholdConfig() { return thresholdConfig; }
    public void setThresholdConfig(String thresholdConfig) { this.thresholdConfig = thresholdConfig; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public Long getSourceRefId() { return sourceRefId; }
    public void setSourceRefId(Long sourceRefId) { this.sourceRefId = sourceRefId; }

    // ============ 行为方法（富领域模型） ============

    /**
     * 规则是否启用。兼容 "1"、"Y"、"true" 三种形式。
     * 加 @JsonIgnore：无它则 Jackson 序列化输出 enabledFlag 派生字段，checkRules Redis 缓存
     * 反序列化 Unrecognized field 命中即 500（2026-10-02 修复）。
     */
    @JsonIgnore
    public boolean isEnabledFlag() {
        return "1".equals(enabled) || "Y".equalsIgnoreCase(enabled) || "true".equalsIgnoreCase(enabled);
    }

    /**
     * 创建当前规则的克隆副本。
     * 克隆后的规则名称由参数指定，enabled 默认为 "1"（启用），
     * id / createTime / updateTime 不复制（由数据库自动生成）。
     */
    public QualityRule clone(String newName) {
        QualityRule cloned = new QualityRule();
        cloned.ruleName = (newName != null && !newName.trim().isEmpty())
                ? newName.trim() : this.ruleName + " (副本)";
        cloned.ruleType = this.ruleType;
        cloned.description = this.description;
        cloned.checkLogicDesc = this.checkLogicDesc;
        cloned.tablespaceFilter = this.tablespaceFilter;
        cloned.tableFilter = this.tableFilter;
        cloned.columnPattern = this.columnPattern;
        cloned.severity = this.severity;
        cloned.enabled = "1";
        cloned.customSql = this.customSql;
        cloned.thresholdConfig = this.thresholdConfig;
        // 克隆出的规则视为手工规则：来源指向原规则的数据元没有意义
        cloned.sourceType = "MANUAL";
        cloned.sourceRefId = null;
        return cloned;
    }
}
