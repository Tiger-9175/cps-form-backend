package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 数据标准条目状态更新 - 请求 DTO
 *
 * <p>用于 PUT /api/form/standard-item/{id}/status 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class StandardItemStatusUpdateRequest {

    /** 条目状态（DRAFT/ACTIVE/DEPRECATED），必填 */
    @NotBlank
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
