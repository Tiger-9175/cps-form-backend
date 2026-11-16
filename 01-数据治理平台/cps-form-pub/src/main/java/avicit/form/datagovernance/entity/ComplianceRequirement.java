package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 合规要求实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class ComplianceRequirement extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 法规名称 */
    private String regulation;
    /** 条款编号 */
    private String articleNo;
    /** 条款标题 */
    private String articleTitle;
    /** 要求文本 */
    private String requirementText;
    /** 类别 */
    private String category;
    /** 严重程度 */
    private String severity;
    /** 生效日期 */
    private String effectiveDate;
    /** 状态 */
    private String status;

    public String getRegulation() { return regulation; }
    public void setRegulation(String regulation) { this.regulation = regulation; }

    public String getArticleNo() { return articleNo; }
    public void setArticleNo(String articleNo) { this.articleNo = articleNo; }

    public String getArticleTitle() { return articleTitle; }
    public void setArticleTitle(String articleTitle) { this.articleTitle = articleTitle; }

    public String getRequirementText() { return requirementText; }
    public void setRequirementText(String requirementText) { this.requirementText = requirementText; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(String effectiveDate) { this.effectiveDate = effectiveDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
