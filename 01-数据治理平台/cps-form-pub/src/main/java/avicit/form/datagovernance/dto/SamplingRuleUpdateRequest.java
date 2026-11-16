package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 抽样规则更新请求 DTO
 *
 * <p>用于 PUT /api/form/sampling/rules/{id} 端点的请求体。</p>
 *
 * <p>当前 Service 层 updateRule 方法仍接收 Map，Controller 内将本 DTO 转为 Map
 * 并补充 path 中的 id 后透传给 Service。</p>
 *
 * <p>字段与 {@link SamplingRuleCreateRequest} 一致，单独建类以便后续差异化扩展。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class SamplingRuleUpdateRequest {

    /** 规则名称，必填 */
    @NotBlank
    private String ruleName;
    /** 是否启用：0/1，可选 */
    private Integer enabled;
    /** 抽样类型，可选 */
    private String sampleType;
    /** 抽样数量，可选 */
    private Integer sampleSize;
    /** 表名，可选 */
    private String tableName;
    /** 抽样条件，可选 */
    private String condition;

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getSampleType() { return sampleType; }
    public void setSampleType(String sampleType) { this.sampleType = sampleType; }

    public Integer getSampleSize() { return sampleSize; }
    public void setSampleSize(Integer sampleSize) { this.sampleSize = sampleSize; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
}
