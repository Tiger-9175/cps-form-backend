package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 质量规则 - 新增请求 DTO
 *
 * <p>与 {@link avicit.form.datagovernance.entity.QualityRule} 字段对齐，
 * 用于 POST /api/form/quality/rules 端点。</p>
 *
 * <p><b>注意</b>：与 {@link QualityCheckRuleCreateRequest} 不同，本 DTO 的 enabled
 * 为 String 类型（"1"/"0"），与 legacy QualityRule 实体保持一致。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class QualityRuleCreateRequest {

    /** 规则名 */
    @NotNull
    private String ruleName;
    /** 规则类型 */
    private String ruleType;
    /** 描述 */
    private String description;
    /** 检查逻辑描述 */
    private String checkLogicDesc;
    /** 表空间过滤 */
    private String tablespaceFilter;
    /** 表过滤 */
    private String tableFilter;
    /** 字段模式 */
    private String columnPattern;
    /** 严重级别:HIGH/MEDIUM/LOW */
    private String severity;
    /** 启用:1/0 */
    private String enabled;
    /** 自定义 SQL */
    private String customSql;
    /** 阈值配置 JSON */
    private String thresholdConfig;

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

    public String getCustomSql() { return customSql; }
    public void setCustomSql(String customSql) { this.customSql = customSql; }

    public String getThresholdConfig() { return thresholdConfig; }
    public void setThresholdConfig(String thresholdConfig) { this.thresholdConfig = thresholdConfig; }
}
