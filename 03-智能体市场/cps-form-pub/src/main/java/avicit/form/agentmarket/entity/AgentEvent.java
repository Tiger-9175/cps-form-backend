package avicit.form.agentmarket.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 智能体行为事件（对应表 DG_AGENT_EVENT）。
 *
 * <p>与调用日志的分工：日志记「调用结果」，事件记「用户动作」。
 * 漏斗（详情 → 发起对话 → 成功回答 → 收藏/评价）靠事件串起来。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-04
 */
public class AgentEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 查看智能体详情 */
    public static final String TYPE_DETAIL_VIEW = "DETAIL_VIEW";
    /** 发起对话（创建会话/开始提问） */
    public static final String TYPE_CHAT_START = "CHAT_START";
    /** 成功拿到回答 */
    public static final String TYPE_CHAT_DONE = "CHAT_DONE";
    /** 收藏 */
    public static final String TYPE_FAVORITE = "FAVORITE";
    /** 评价 */
    public static final String TYPE_REVIEW = "REVIEW";
    /** 打开第三方地址（iframe） */
    public static final String TYPE_IFRAME_OPEN = "IFRAME_OPEN";

    private Long id;
    private Long agentId;
    private String agentName;
    private String userId;
    private String userName;
    private String deptId;
    private String deptName;
    private String unitCode;
    private String eventType;
    private Long conversationId;
    private Long refId;
    private String extJson;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }

    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getDeptId() { return deptId; }
    public void setDeptId(String deptId) { this.deptId = deptId; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getUnitCode() { return unitCode; }
    public void setUnitCode(String unitCode) { this.unitCode = unitCode; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }

    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }

    public String getExtJson() { return extJson; }
    public void setExtJson(String extJson) { this.extJson = extJson; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
