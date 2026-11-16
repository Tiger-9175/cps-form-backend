package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 画像指标状态更新 - 请求 DTO
 *
 * <p>用于 PUT /api/form/profile-metrics/{id}/status 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ProfileMetricStatusUpdateRequest {

    /** 启用状态：1=启用 / 0=禁用，必填 */
    @NotNull
    private Integer status;

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
