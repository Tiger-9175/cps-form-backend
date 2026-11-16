package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 识别规则实体 (CLASSIFICATION_RULE)
 * 支持字段名模式识别(COLUMN_NAME_PATTERN)等规则类型
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * @author datagovernance Team
 */
public class ClassificationRule extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 规则名称 */
    private String ruleName;

    /** 规则类型:COLUMN_NAME_PATTERN/TABLE_NAME_PATTERN/COLUMN_DATA_PATTERN */
    private String ruleType;

    /** 规则配置（JSON 格式，包含正则、阈值等） */
    private String ruleConfig;

    /** 目标分级编码 */
    private String targetGradeCode;

    /** 目标分类 ID */
    private Long targetCategoryId;

    /** 优先级（数值越小优先级越高） */
    private Integer priority;

    /** 是否启用:Y/N */
    private String enabled;

    /** 作用范围类型 */
    private String scopeType;

    /** 描述说明 */
    private String description;

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getRuleConfig() { return ruleConfig; }
    public void setRuleConfig(String ruleConfig) { this.ruleConfig = ruleConfig; }

    public String getTargetGradeCode() { return targetGradeCode; }
    public void setTargetGradeCode(String targetGradeCode) { this.targetGradeCode = targetGradeCode; }

    public Long getTargetCategoryId() { return targetCategoryId; }
    public void setTargetCategoryId(Long targetCategoryId) { this.targetCategoryId = targetCategoryId; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    // ============ 行为方法（富领域模型） ============

    /** 规则是否启用。兼容 "Y"、"1"、"true" 三种形式。 */
    public boolean isEnabledFlag() {
        return "Y".equalsIgnoreCase(enabled) || "1".equals(enabled) || "true".equalsIgnoreCase(enabled);
    }

    /** 启用规则 */
    public void enable() {
        this.enabled = "Y";
    }

    /** 禁用规则 */
    public void disable() {
        this.enabled = "N";
    }

    /**
     * 切换启用/禁用状态。
     * 当前为 Y → 变为 N；否则 → 变为 Y。
     *
     * @return 切换后的新状态字符串
     */
    public String toggleEnabled() {
        this.enabled = isEnabledFlag() ? "N" : "Y";
        return this.enabled;
    }
}
