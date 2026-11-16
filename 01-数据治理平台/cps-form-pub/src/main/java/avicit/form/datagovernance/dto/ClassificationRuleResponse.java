package avicit.form.datagovernance.dto;

/**
 * 分类识别规则 - 响应 DTO
 *
 * <p>包含所有字段（含 id/createTime/updateTime/createBy/updateBy）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ClassificationRuleResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 规则名 */
    private String ruleName;

    /** 规则类型:COLUMN_NAME_PATTERN/TABLE_NAME_PATTERN/COLUMN_DATA_PATTERN */
    private String ruleType;

    /** 正则表达式 */
    private String pattern;

    /** 目标分级 */
    private String targetGrade;

    /** 优先级 */
    private Integer priority;

    /** 启用:1/0 */
    private Integer enabled;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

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