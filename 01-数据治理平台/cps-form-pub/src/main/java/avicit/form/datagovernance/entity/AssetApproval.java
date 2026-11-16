package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 资产审批实体 (ASSET_APPROVAL)
 *
 * <p>记录资产发布/变更/下线等操作的审批流程单据，含申请人、审批人、审批节点与状态等信息。
 * 继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>approvalCode ↔ APPROVAL_CODE 审批单号</li>
 *   <li>approvalType ↔ APPROVAL_TYPE 审批类型</li>
 *   <li>businessObjectId/Name ↔ BUSINESS_OBJECT_ID/NAME 业务对象</li>
 *   <li>applicantUserId/Name/DeptId/DeptName ↔ APPLICANT_* 申请人信息</li>
 *   <li>currentNode ↔ CURRENT_NODE 当前节点</li>
 *   <li>approvalStatus ↔ APPROVAL_STATUS 审批状态</li>
 *   <li>approverUserId/Name ↔ APPROVER_USER_ID/NAME 审批人</li>
 *   <li>changeDetail ↔ CHANGE_DETAIL 变更明细</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetApproval extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 审批单号（唯一） */
    private String approvalCode;
    /** 审批类型：publish-发布 / change-变更 / offline-下线 */
    private String approvalType;
    /** 关联业务对象ID（关联 BUSINESS_OBJECT） */
    private Long businessObjectId;
    /** 业务对象名称（冗余，便于审批展示） */
    private String businessObjectName;
    /** 申请人用户ID */
    private Long applicantUserId;
    /** 申请人姓名 */
    private String applicantUserName;
    /** 申请人部门ID */
    private Long applicantDeptId;
    /** 申请人部门名称 */
    private String applicantDeptName;
    /** 申请原因 */
    private String applyReason;
    /** 申请时间（yyyy-MM-dd HH:mm:ss） */
    private String applyTime;
    /** 当前审批节点 */
    private String currentNode;
    /** 审批状态：pending-待审批 / approved-已通过 / rejected-已驳回 */
    private String approvalStatus;
    /** 审批人用户ID */
    private Long approverUserId;
    /** 审批人姓名 */
    private String approverUserName;
    /** 审批时间（yyyy-MM-dd HH:mm:ss） */
    private String approveTime;
    /** 审批意见 */
    private String approveComment;
    /** 变更明细（JSON 串，记录字段级变更） */
    private String changeDetail;

    public String getApprovalCode() { return approvalCode; }
    public void setApprovalCode(String approvalCode) { this.approvalCode = approvalCode; }

    public String getApprovalType() { return approvalType; }
    public void setApprovalType(String approvalType) { this.approvalType = approvalType; }

    public Long getBusinessObjectId() { return businessObjectId; }
    public void setBusinessObjectId(Long businessObjectId) { this.businessObjectId = businessObjectId; }

    public String getBusinessObjectName() { return businessObjectName; }
    public void setBusinessObjectName(String businessObjectName) { this.businessObjectName = businessObjectName; }

    public Long getApplicantUserId() { return applicantUserId; }
    public void setApplicantUserId(Long applicantUserId) { this.applicantUserId = applicantUserId; }

    public String getApplicantUserName() { return applicantUserName; }
    public void setApplicantUserName(String applicantUserName) { this.applicantUserName = applicantUserName; }

    public Long getApplicantDeptId() { return applicantDeptId; }
    public void setApplicantDeptId(Long applicantDeptId) { this.applicantDeptId = applicantDeptId; }

    public String getApplicantDeptName() { return applicantDeptName; }
    public void setApplicantDeptName(String applicantDeptName) { this.applicantDeptName = applicantDeptName; }

    public String getApplyReason() { return applyReason; }
    public void setApplyReason(String applyReason) { this.applyReason = applyReason; }

    public String getApplyTime() { return applyTime; }
    public void setApplyTime(String applyTime) { this.applyTime = applyTime; }

    public String getCurrentNode() { return currentNode; }
    public void setCurrentNode(String currentNode) { this.currentNode = currentNode; }

    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }

    public Long getApproverUserId() { return approverUserId; }
    public void setApproverUserId(Long approverUserId) { this.approverUserId = approverUserId; }

    public String getApproverUserName() { return approverUserName; }
    public void setApproverUserName(String approverUserName) { this.approverUserName = approverUserName; }

    public String getApproveTime() { return approveTime; }
    public void setApproveTime(String approveTime) { this.approveTime = approveTime; }

    public String getApproveComment() { return approveComment; }
    public void setApproveComment(String approveComment) { this.approveComment = approveComment; }

    public String getChangeDetail() { return changeDetail; }
    public void setChangeDetail(String changeDetail) { this.changeDetail = changeDetail; }
}
