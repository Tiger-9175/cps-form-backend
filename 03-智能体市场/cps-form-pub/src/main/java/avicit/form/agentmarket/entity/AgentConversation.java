package avicit.form.agentmarket.entity;

/**
 * 人机交互会话实体（对应表 DG_AGENT_CONVERSATION）
 *
 * <p>一次会话 = 「某个用户」×「某个智能体」×「一条对话线程」，
 * 是「个人交互历史」的核心载体：会话列表按 USER_ID 隔离，
 * 用户只能看到、也只能续聊自己的会话。</p>
 *
 * <p>与 Dify 的对应关系：{@code difyConversationId} 保存 Dify 返回的
 * conversation_id，用于多轮追问时续接上下文；首轮为空，首答后回写。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
public class AgentConversation extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 新建会话的默认标题（首问后自动替换） */
    public static final String DEFAULT_TITLE = "新对话";

    /** 智能体 ID（DG_AGENT.ID） */
    private Long agentId;

    /** 智能体名称（冗余，列表展示免回表） */
    private String agentName;

    /** 会话归属用户（请求头 X-User-Id） */
    private String userId;

    /** 会话归属用户姓名 */
    private String userName;

    /** 会话标题（默认取首问前 40 字，可重命名） */
    private String title;

    /** Dify 会话 ID（多轮上下文续聊用，首答后回写） */
    private String difyConversationId;

    /** 消息条数（含提问与回答） */
    private Long messageCount;

    /** 最近一次对话时间（yyyy-MM-dd HH:mm:ss） */
    private String lastTime;

    /** 软删除标记：0 正常 / 1 已删 */
    private String delFlag;

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }

    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDifyConversationId() { return difyConversationId; }
    public void setDifyConversationId(String difyConversationId) { this.difyConversationId = difyConversationId; }

    public Long getMessageCount() { return messageCount; }
    public void setMessageCount(Long messageCount) { this.messageCount = messageCount; }

    public String getLastTime() { return lastTime; }
    public void setLastTime(String lastTime) { this.lastTime = lastTime; }

    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
}
