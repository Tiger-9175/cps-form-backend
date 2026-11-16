package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 质量检查执行请求 DTO
 *
 * <p>用于 POST /api/form/quality/issues/run-check 与 /check 端点的请求体。</p>
 *
 * <p><b>字段说明</b>：</p>
 * <ul>
 *   <li>scopeType: 检查范围类型，ALL / TABLESPACE / TABLE</li>
 *   <li>scopeConfig: 范围配置 JSON，根据 scopeType 不同结构不同</li>
 *   <li>ruleTypes: 逗号分隔的规则类型，空串表示全部规则</li>
 *   <li>operator: 操作人标识，默认 SYSTEM</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class QualityCheckRunRequest {

    /** 检查范围类型：ALL / TABLESPACE / TABLE */
    @NotNull
    private String scopeType;

    /** 范围配置 JSON：tablespaces[] 或 tables[{ts,tn}] */
    private String scopeConfig;

    /** 规则类型（逗号分隔），空=全部 */
    private String ruleTypes;

    /** 操作人标识 */
    private String operator;

    public String getScopeType() {
        return scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    public String getScopeConfig() {
        return scopeConfig;
    }

    public void setScopeConfig(String scopeConfig) {
        this.scopeConfig = scopeConfig;
    }

    public String getRuleTypes() {
        return ruleTypes;
    }

    public void setRuleTypes(String ruleTypes) {
        this.ruleTypes = ruleTypes;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }
}
