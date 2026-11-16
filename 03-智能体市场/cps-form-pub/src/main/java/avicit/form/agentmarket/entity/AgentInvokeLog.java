package avicit.form.agentmarket.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 智能体调用日志实体（对应表 DG_AGENT_INVOKE_LOG）
 *
 * <p>为「用量看板」提供原始度量数据：谁、在什么时候、用了哪个智能体、
 * 走的哪个渠道、耗时多少、成功还是失败。</p>
 *
 * <p>埋点写入统一走 {@code AgentMarketService#recordInvoke}，失败只告警、
 * 不影响主流程（度量数据不能拖垮业务调用）。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-25
 */
public class AgentInvokeLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 渠道：流式对话 POST /{id}/chat */
    public static final String CHANNEL_CHAT = "CHAT";

    /** 渠道：阻塞对话 POST /{id}/chat-blocking */
    public static final String CHANNEL_BLOCKING = "BLOCKING";

    /** 渠道：地址模式（iframe 打开智能体）POST /{id}/use */
    public static final String CHANNEL_IFRAME = "IFRAME";

    /** 状态：成功 */
    public static final String STATUS_SUCCESS = "SUCCESS";

    /** 状态：失败 */
    public static final String STATUS_FAIL = "FAIL";

    /** 主键 */
    private Long id;

    /** 智能体 ID */
    private Long agentId;

    /** 智能体名称（冗余，避免统计时回表） */
    private String agentName;

    /** 调用人 ID（请求头 X-User-Id，可为空） */
    private String userId;

    /** 调用人姓名（请求头 X-User-Name，可为空） */
    private String userName;

    /** 单位（部门）ID 快照：埋点时按用户解析写入，避免统计时回查平台库 */
    private String deptId;

    /** 单位（部门）名称快照 */
    private String deptName;

    /** 组织编码（平台口径） */
    private String unitCode;

    /** 关联会话 ID（DG_AGENT_CONVERSATION.ID，地址模式/阻塞模式可为空） */
    private Long conversationId;

    /** 首字延迟（毫秒）：从发起到收到第一段回答，衡量体感快慢 */
    private Long ttftMs;

    /** 调用渠道：CHAT / BLOCKING / IFRAME */
    private String channel;

    /** 调用结果：SUCCESS / FAIL */
    private String status;

    /** 耗时（毫秒） */
    private Long costMs;

    /** 失败原因（截断保存，排障用） */
    private String errorMsg;

    /** 调用时间 */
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

    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }

    public Long getTtftMs() { return ttftMs; }
    public void setTtftMs(Long ttftMs) { this.ttftMs = ttftMs; }

    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getCostMs() { return costMs; }
    public void setCostMs(Long costMs) { this.costMs = costMs; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
