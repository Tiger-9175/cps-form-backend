package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 业务术语 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段；不含 createTime/updateTime/approvalTime 等审计字段。</p>
 *
 * <p>用于 PUT /api/form/business-term/{id} 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessTermUpdateRequest {

    /** 主键 ID（由 path 提供） */
    private Long id;
    /** 术语编码 */
    private String termCode;
    /** 术语名称 */
    @NotNull
    private String termName;
    /** 定义说明 */
    private String definition;
    /** 所属业务域 ID */
    private Long domainId;
    /** 状态：DRAFT/PENDING/APPROVED/REJECTED */
    private String status;
    /** 申请人 */
    private String applicant;
    /** 关联表（逗号分隔或 JSON） */
    private String relatedTables;
    /** 关联字段（逗号分隔或 JSON） */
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

    public String getRelatedTables() { return relatedTables; }
    public void setRelatedTables(String relatedTables) { this.relatedTables = relatedTables; }

    public String getRelatedColumns() { return relatedColumns; }
    public void setRelatedColumns(String relatedColumns) { this.relatedColumns = relatedColumns; }
}
