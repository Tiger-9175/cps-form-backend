package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 匹配规则 (MDM_MATCH_RULE)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmMatchRule {

    private Long id;
    private Long domainId;
    private String ruleName;
    private String matchType;
    private String matchAttrIds;
    private Double threshold;
    private String enabled;
    private String createTime;
    private String updateTime;

    // ===== 2026-11-23 补齐：表有列但实体缺失的映射 =====
    /** 规则类型（EXACT / FUZZY / CUSTOM） */
    private String ruleType;
    /** 参与匹配的字段（逗号分隔字段名） */
    private String matchAttributes;
    /** 模糊匹配阈值（0~1） */
    private Double fuzzyThreshold;
    /** 字段权重配置（JSON） */
    private String weightConfig;
    /** 规则优先级，数字越小越先执行 */
    private Integer priority;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getMatchType() { return matchType; }
    public void setMatchType(String matchType) { this.matchType = matchType; }

    public String getMatchAttrIds() { return matchAttrIds; }
    public void setMatchAttrIds(String matchAttrIds) { this.matchAttrIds = matchAttrIds; }

    public Double getThreshold() { return threshold; }
    public void setThreshold(Double threshold) { this.threshold = threshold; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "MdmMatchRule{" +
                "id=" + id +
                ", domainId=" + domainId +
                ", ruleName='" + ruleName + '\'' +
                ", matchType='" + matchType + '\'' +
                ", matchAttrIds='" + matchAttrIds + '\'' +
                ", threshold=" + threshold +
                ", enabled='" + enabled + '\'' +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                '}';
    }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getMatchAttributes() { return matchAttributes; }
    public void setMatchAttributes(String matchAttributes) { this.matchAttributes = matchAttributes; }

    public Double getFuzzyThreshold() { return fuzzyThreshold; }
    public void setFuzzyThreshold(Double fuzzyThreshold) { this.fuzzyThreshold = fuzzyThreshold; }

    public String getWeightConfig() { return weightConfig; }
    public void setWeightConfig(String weightConfig) { this.weightConfig = weightConfig; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
}
