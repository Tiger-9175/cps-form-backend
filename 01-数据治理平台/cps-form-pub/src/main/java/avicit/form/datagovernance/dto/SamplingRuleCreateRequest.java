package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 抽样规则新增请求 DTO
 *
 * <p>用于 POST /api/form/sampling/rules 端点的请求体。</p>
 *
 * <p>当前 Service 层 createRule 方法仍接收 Map，Controller 内将本 DTO 转为 Map 透传。
 * 若 enabled 为空，Controller 会默认填充 1。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class SamplingRuleCreateRequest {

    /** 规则名称，必填 */
    @NotBlank
    private String ruleName;
    /** 是否启用：0/1，可选，默认 1 */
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
