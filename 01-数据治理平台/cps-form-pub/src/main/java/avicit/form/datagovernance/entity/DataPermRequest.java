package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.util.Date;

/**
 * 数据权限申请实体 (DATA_PERM_REQUEST)
 * <p>
 * 普通用户申请访问受限数据时创建。审批不在本项目完成，
 * STATUS 字段由外部流程引擎回写（PENDING→APPROVED/REJECTED）。
 * </p>
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class DataPermRequest extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String applicant;
    private String objectType;     // TABLE / DOMAIN
    private String tableName;
    private Long domainId;
    private String requestLevel;
    private String reason;
    private String status;         // PENDING / APPROVED / REJECTED
    private String reviewer;
    private Date reviewTime;
    private String reviewComment;
    private Date expireTime;

    // ======== Getter / Setter ========

    public String getApplicant() { return applicant; }
    public void setApplicant(String applicant) { this.applicant = applicant; }

    public String getObjectType() { return objectType; }
    public void setObjectType(String objectType) { this.objectType = objectType; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getRequestLevel() { return requestLevel; }
    public void setRequestLevel(String requestLevel) { this.requestLevel = requestLevel; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReviewer() { return reviewer; }
    public void setReviewer(String reviewer) { this.reviewer = reviewer; }

    public Date getReviewTime() { return reviewTime; }
    public void setReviewTime(Date reviewTime) { this.reviewTime = reviewTime; }

    public String getReviewComment() { return reviewComment; }
    public void setReviewComment(String reviewComment) { this.reviewComment = reviewComment; }

    public Date getExpireTime() { return expireTime; }
    public void setExpireTime(Date expireTime) { this.expireTime = expireTime; }
}
