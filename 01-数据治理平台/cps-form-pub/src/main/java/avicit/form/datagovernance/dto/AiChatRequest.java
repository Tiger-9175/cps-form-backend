package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * AI 对话请求 DTO
 *
 * <p>用于 POST /api/form/ai/chat 端点的请求体。</p>
 *
 * <p>当前 Service 层 chat 方法仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AiChatRequest {

    /** 用户输入的消息内容，必填 */
    @NotBlank
    private String message;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
