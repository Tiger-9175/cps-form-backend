package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 关系人工审查 - 确认请求 DTO
 *
 * <p>用于 POST /api/form/relation/confirm-review 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class RelationConfirmReviewRequest {

    /** 关系 ID */
    @NotNull
    private Long relationId;
    /** 审核动作: APPROVE/REJECT */
    @NotBlank
    private String action;

    public Long getRelationId() { return relationId; }
    public void setRelationId(Long relationId) { this.relationId = relationId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
}
