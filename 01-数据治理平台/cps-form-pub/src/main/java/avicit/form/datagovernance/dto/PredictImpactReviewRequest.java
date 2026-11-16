package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 影响预测审核 - 请求 DTO
 *
 * <p>用于 PUT /api/form/column-lineage/predict-impact/{id}/review 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class PredictImpactReviewRequest {

    /** 审核动作：approve(批准) / reject(拒绝) */
    @NotBlank
    private String action;

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
}
