package avicit.form.agentmarket.entity;

/**
 * 人机交互消息实体（对应表 DG_AGENT_MESSAGE）
 *
 * <p>一条消息属于一个会话，角色为 {@link #ROLE_USER}（提问）或
 * {@link #ROLE_ASSISTANT}（回答）。回答正文为流式增量拼接后的完整文本，
 * 即使中途失败也会保留已生成的部分，避免用户看到「答了一半就消失」。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
public class AgentMessage extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 角色：用户提问 */
    public static final String ROLE_USER = "USER";

    /** 角色：助手回答 */
    public static final String ROLE_ASSISTANT = "ASSISTANT";

    /** 状态：成功 */
    public static final String STATUS_SUCCESS = "SUCCESS";

    /** 状态：失败（保留已生成的部分内容） */
    public static final String STATUS_FAIL = "FAIL";

    /** 所属会话（DG_AGENT_CONVERSATION.ID） */
    private Long conversationId;

    /** 智能体 ID（冗余，便于统计/排障） */
    private Long agentId;

    /** 归属用户（冗余，便于按用户审计） */
    private String userId;

    /** 角色：USER / ASSISTANT */
    private String role;

    /** 消息正文 */
    private String content;

    /** 状态：SUCCESS / FAIL */
    private String status;

    /** 回答耗时（毫秒） */
    private Long costMs;

    /** 失败原因（截断保存） */
    private String errorMsg;

    /**
     * 提问携带的附件快照（JSON 数组：fileName / uploadFileId / fileType），可空。
     *
     * <p>附件本身由 Dify 保存，这里只留可读元数据，用于历史回放时展示
     * 「这条提问带了哪些文件」，不做文件内容存储。</p>
     */
    private String attachments;

    /** 软删除标记：0 正常 / 1 已删 */
    private String delFlag;

    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getCostMs() { return costMs; }
    public void setCostMs(Long costMs) { this.costMs = costMs; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public String getAttachments() { return attachments; }
    public void setAttachments(String attachments) { this.attachments = attachments; }

    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
}
