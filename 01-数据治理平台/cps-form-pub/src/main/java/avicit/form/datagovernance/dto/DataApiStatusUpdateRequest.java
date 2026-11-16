package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * API 状态更新请求 DTO
 *
 * <p>用于 PUT /api/form/api-config/{id}/status 端点的请求体。</p>
 *
 * <p>注意：当前 Controller 的 updateStatus 方法为空壳实现，仅做参数校验后返回成功，
 * 业务逻辑待后续补全。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataApiStatusUpdateRequest {

    /** 目标状态（DRAFT/PENDING/APPROVED/PUBLISHED/REJECTED/DEPRECATED），必填 */
    @NotBlank
    private String status;
    /** 状态变更原因，可选 */
    private String reason;
    /** 操作人，可选 */
    private String operator;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
