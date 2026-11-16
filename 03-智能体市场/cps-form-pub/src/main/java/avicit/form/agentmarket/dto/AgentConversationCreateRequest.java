package avicit.form.agentmarket.dto;

import javax.validation.constraints.NotNull;

/**
 * 新建人机交互会话入参。
 *
 * <p>会话按用户隔离，{@code userId} 一律由服务端从请求头 X-User-Id 取，
 * 前端不得传，避免伪造他人会话。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
public class AgentConversationCreateRequest {

    /** 智能体 ID（必填） */
    @NotNull(message = "智能体 ID 不能为空")
    private Long agentId;

    /** 智能体名称（可选，服务端会以库中名称校正） */
    private String agentName;

    /** 会话标题（可选，默认「新对话」，首问后自动替换） */
    private String title;

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }

    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
}
