package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 合并日志 (MDM_MERGE_LOG)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmMergeLog {

    private Long id;
    private Long recordId;
    private String mergeType;
    private Long sourceRecordId;
    private Long targetRecordId;
    private String mergeUser;
    private String mergeTime;
    private String description;

    // ===== 2026-11-23 补齐：表有列但实体缺失的映射 =====
    /** 所属主数据域 */
    private Long domainId;
    /** 合并时的相似度 */
    private Double similarity;
    /** 命中/使用的匹配规则说明 */
    private String matchRuleDesc;
    /** 字段级合并决策（JSON：字段→取值来源） */
    private String resolutionJson;
    /** 操作人 */
    private String operator;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public String getMergeType() { return mergeType; }
    public void setMergeType(String mergeType) { this.mergeType = mergeType; }

    public Long getSourceRecordId() { return sourceRecordId; }
    public void setSourceRecordId(Long sourceRecordId) { this.sourceRecordId = sourceRecordId; }

    public Long getTargetRecordId() { return targetRecordId; }
    public void setTargetRecordId(Long targetRecordId) { this.targetRecordId = targetRecordId; }

    public String getMergeUser() { return mergeUser; }
    public void setMergeUser(String mergeUser) { this.mergeUser = mergeUser; }

    public String getMergeTime() { return mergeTime; }
    public void setMergeTime(String mergeTime) { this.mergeTime = mergeTime; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return "MdmMergeLog{" +
                "id=" + id +
                ", recordId=" + recordId +
                ", mergeType='" + mergeType + '\'' +
                ", sourceRecordId=" + sourceRecordId +
                ", targetRecordId=" + targetRecordId +
                ", mergeUser='" + mergeUser + '\'' +
                ", mergeTime='" + mergeTime + '\'' +
                ", description='" + description + '\'' +
                '}';
    }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public Double getSimilarity() { return similarity; }
    public void setSimilarity(Double similarity) { this.similarity = similarity; }

    public String getMatchRuleDesc() { return matchRuleDesc; }
    public void setMatchRuleDesc(String matchRuleDesc) { this.matchRuleDesc = matchRuleDesc; }

    public String getResolutionJson() { return resolutionJson; }
    public void setResolutionJson(String resolutionJson) { this.resolutionJson = resolutionJson; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
