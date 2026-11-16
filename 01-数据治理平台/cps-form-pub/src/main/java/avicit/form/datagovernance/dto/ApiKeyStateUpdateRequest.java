package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * API Key 状态变更请求 DTO
 *
 * <p>用于 POST /api/form/api-key/suspend 和 /api/form/api-key/revoke 端点的请求体。</p>
 *
 * <p>两个端点共用本 DTO，Controller 内根据端点语义补充 action 字段（SUSPEND/REVOKE）
 * 后转为 Map 透传给 Service。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ApiKeyStateUpdateRequest {

    /** 待变更状态的 API Key 主键 ID，必填 */
    @NotNull
    private Long keyId;
    /** 操作原因，可选 */
    private String reason;
    /** 操作人，可选 */
    private String operator;

    public Long getKeyId() { return keyId; }
    public void setKeyId(Long keyId) { this.keyId = keyId; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
