package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 编码规则 (MDM_CODE_RULE)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmCodeRule {

    private Long id;
    private Long domainId;
    private String ruleType;
    private String ruleName;
    private String rulePattern;
    private String prefix;
    private Integer includeDomain;
    private String dateFormat;
    private Integer seqLength;
    private Long currentSeq;
    private Integer includeDate;
    private Integer randomLength;
    private String separator;
    /** 是否启用：1 启用 / 0 停用（对应 ENABLED 列） */
    private Integer enabled;
    private String description;
    private String createTime;
    private String updateTime;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRulePattern() { return rulePattern; }
    public void setRulePattern(String rulePattern) { this.rulePattern = rulePattern; }

    public String getPrefix() { return prefix; }
    public void setPrefix(String prefix) { this.prefix = prefix; }

    public Integer getIncludeDomain() { return includeDomain; }
    public void setIncludeDomain(Integer includeDomain) { this.includeDomain = includeDomain; }

    public String getDateFormat() { return dateFormat; }
    public void setDateFormat(String dateFormat) { this.dateFormat = dateFormat; }

    public Integer getSeqLength() { return seqLength; }
    public void setSeqLength(Integer seqLength) { this.seqLength = seqLength; }

    public Long getCurrentSeq() { return currentSeq; }
    public void setCurrentSeq(Long currentSeq) { this.currentSeq = currentSeq; }

    public Integer getIncludeDate() { return includeDate; }
    public void setIncludeDate(Integer includeDate) { this.includeDate = includeDate; }

    public Integer getRandomLength() { return randomLength; }
    public void setRandomLength(Integer randomLength) { this.randomLength = randomLength; }

    public String getSeparator() { return separator; }
    public void setSeparator(String separator) { this.separator = separator; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "MdmCodeRule{" +
                "id=" + id +
                ", domainId=" + domainId +
                ", ruleType='" + ruleType + '\'' +
                ", prefix='" + prefix + '\'' +
                ", dateFormat='" + dateFormat + '\'' +
                ", seqLength=" + seqLength +
                ", currentSeq=" + currentSeq +
                ", separator='" + separator + '\'' +
                ", description='" + description + '\'' +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                '}';
    }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
}
