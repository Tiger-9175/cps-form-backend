package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 资产审批请求 DTO
 *
 * <p>用于审批人对资产审批单据进行审批操作。
 * 必填：approvalId（审批单ID）、action（审批动作 approve/reject）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetApprovalRequest {

    /** 审批单ID（必填） */
    @NotNull(message = "审批单ID不能为空")
    private Long approvalId;

    /** 审批动作：approve-通过 / reject-驳回（必填） */
    @NotBlank(message = "审批动作不能为空")
    private String action;

    /** 审批意见（驳回时建议填写） */
    private String comment;

    public Long getApprovalId() { return approvalId; }
    public void setApprovalId(Long approvalId) { this.approvalId = approvalId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
