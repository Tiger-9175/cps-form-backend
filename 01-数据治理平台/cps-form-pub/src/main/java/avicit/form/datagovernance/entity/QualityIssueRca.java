package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 质量问题根因分析实体
 *
 * @author datagovernance Team
 */
public class QualityIssueRca extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 问题ID */
    private String issueId;
    /** 规则ID */
    private Long ruleId;
    /** 表名 */
    private String tableName;
    /** 问题描述 */
    private String issueDesc;
    /** 根因分析 */
    private String rootCauses;
    /** 关联变更 */
    private String relatedChanges;
    /** 关联表 */
    private String relatedTables;
    /** 关联作业 */
    private String relatedJobs;
    /** 置信度 */
    private Double confidence;
    /** 建议 */
    private String recommendation;
    /** 分析人 */
    private String analyst;
    /** 状态 */
    private String status;
    /** 分析时间 */
    private String analyzeTime;

    public String getIssueId() { return issueId; }
    public void setIssueId(String issueId) { this.issueId = issueId; }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getIssueDesc() { return issueDesc; }
    public void setIssueDesc(String issueDesc) { this.issueDesc = issueDesc; }

    public String getRootCauses() { return rootCauses; }
    public void setRootCauses(String rootCauses) { this.rootCauses = rootCauses; }

    public String getRelatedChanges() { return relatedChanges; }
    public void setRelatedChanges(String relatedChanges) { this.relatedChanges = relatedChanges; }

    public String getRelatedTables() { return relatedTables; }
    public void setRelatedTables(String relatedTables) { this.relatedTables = relatedTables; }

    public String getRelatedJobs() { return relatedJobs; }
    public void setRelatedJobs(String relatedJobs) { this.relatedJobs = relatedJobs; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getRecommendation() { return recommendation; }
    public void setRecommendation(String recommendation) { this.recommendation = recommendation; }

    public String getAnalyst() { return analyst; }
    public void setAnalyst(String analyst) { this.analyst = analyst; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAnalyzeTime() { return analyzeTime; }
    public void setAnalyzeTime(String analyzeTime) { this.analyzeTime = analyzeTime; }
}
