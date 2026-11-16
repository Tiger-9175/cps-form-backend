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
}
