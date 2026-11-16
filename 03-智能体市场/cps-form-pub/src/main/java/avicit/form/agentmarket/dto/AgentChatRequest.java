package avicit.form.agentmarket.dto;

/**
 * 流式对话入参（会话 ID 走路径参数，此处只承载问题）。
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
public class AgentChatRequest {

    /** 用户提问 */
    private String question;

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
}
