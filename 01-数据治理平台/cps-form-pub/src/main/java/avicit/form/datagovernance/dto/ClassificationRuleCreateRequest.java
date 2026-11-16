package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 分类识别规则 - 新增请求 DTO
 *
 * <p>不含 id/createTime/updateTime 等审计字段（由系统自动填充）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ClassificationRuleCreateRequest {

    /** 规则名 */
    @NotNull
    private String ruleName;

    /** 规则类型:COLUMN_NAME_PATTERN/TABLE_NAME_PATTERN/COLUMN_DATA_PATTERN */
    @NotNull
    private String ruleType;

    /** 正则表达式 */
    private String pattern;

    /** 目标分级 */
    private String targetGrade;

    /** 优先级 */
    private Integer priority;

    /** 启用:1/0 */
    private Integer enabled;

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }

    public String getTargetGrade() { return targetGrade; }
    public void setTargetGrade(String targetGrade) { this.targetGrade = targetGrade; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

}