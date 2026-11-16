package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 监控规则更新请求 DTO
 *
 * <p>用于 PUT /api/form/changes/monitor-rules/{id} 端点的请求体。</p>
 *
 * <p>当前 Service 层 updateRule 方法仍接收 Map，Controller 内将本 DTO 转为 Map
 * 并补充 path 中的 id 后透传给 Service。</p>
 *
 * <p>字段与 {@link ChangeMonitorRuleCreateRequest} 一致，单独建类以便后续差异化扩展。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ChangeMonitorRuleUpdateRequest {

    /** 规则名称，必填 */
    @NotBlank
    private String ruleName;
    /** 规则类型，必填 */
    @NotBlank
    private String ruleType;
    /** 监控表名，可选 */
    private String tableName;
    /** Schema 匹配模式，可选 */
    private String schemaPattern;
    /** 是否启用：0/1，可选 */
    private Integer enabled;
    /** 描述说明，可选 */
    private String description;

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getSchemaPattern() { return schemaPattern; }
    public void setSchemaPattern(String schemaPattern) { this.schemaPattern = schemaPattern; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
