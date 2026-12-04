package avicit.form.agentmarket.dto;

import java.util.List;

/**
 * 流式对话入参（会话 ID 走路径参数，此处承载问题与附件）。
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
public class AgentChatRequest {

    /** 用户提问 */
    private String question;

    /**
     * 本轮携带的附件（已上传到 Dify 的文件引用），可空。
     *
     * <p>只有智能体开启「允许上传附件」时才接受；否则后端直接拒绝，
     * 避免绕过前端隐藏入口后仍能往不支持附件的 Dify 应用塞文件。</p>
     */
    private List<AgentChatAttachment> attachments;

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public List<AgentChatAttachment> getAttachments() { return attachments; }
    public void setAttachments(List<AgentChatAttachment> attachments) { this.attachments = attachments; }
}
