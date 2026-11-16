package avicit.form.datagovernance.entity;

/**
 * 业务术语实体 (BUSINESS_TERM)
 *
 * @author datagovernance Team
 */
public class BusinessTerm {

    private Long id;
    private String termCode;
    private String termName;
    private String definition;
    private Long domainId;
    private String status;
    private String applicant;
    private String approver;
    private String approvalComment;
    private String createTime;
    private String updateTime;
    private String approvalTime;
    private String relatedTables;
    private String relatedColumns;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTermCode() { return termCode; }
    public void setTermCode(String termCode) { this.termCode = termCode; }

    public String getTermName() { return termName; }
    public void setTermName(String termName) { this.termName = termName; }

    public String getDefinition() { return definition; }
    public void setDefinition(String definition) { this.definition = definition; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getApplicant() { return applicant; }
    public void setApplicant(String applicant) { this.applicant = applicant; }

    public String getApprover() { return approver; }
    public void setApprover(String approver) { this.approver = approver; }

    public String getApprovalComment() { return approvalComment; }
    public void setApprovalComment(String approvalComment) { this.approvalComment = approvalComment; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getApprovalTime() { return approvalTime; }
    public void setApprovalTime(String approvalTime) { this.approvalTime = approvalTime; }

    public String getRelatedTables() { return relatedTables; }
    public void setRelatedTables(String relatedTables) { this.relatedTables = relatedTables; }

    public String getRelatedColumns() { return relatedColumns; }
    public void setRelatedColumns(String relatedColumns) { this.relatedColumns = relatedColumns; }
}
