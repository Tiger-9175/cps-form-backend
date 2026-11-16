package avicit.form.datagovernance.dto;

/**
 * 安全风险处理/解决 - 请求 DTO
 *
 * <p>用于 PUT /api/form/security/risk-handle/{id} 与
 * PUT /api/form/security/risk-resolve/{id} 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class SecurityRiskHandleRequest {

    /** 处理人，可选，默认 "当前用户" */
    private String handler;

    public String getHandler() { return handler; }
    public void setHandler(String handler) { this.handler = handler; }
}
