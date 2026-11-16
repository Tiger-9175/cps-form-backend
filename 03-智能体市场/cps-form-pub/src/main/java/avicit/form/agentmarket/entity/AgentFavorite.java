package avicit.form.agentmarket.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 智能体收藏关系实体（对应表 DG_AGENT_FAVORITE）
 *
 * <p>记录「用户 → 智能体」的收藏关系，用于市场收藏状态与「我的收藏」列表。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
public class AgentFavorite implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 智能体 ID（关联 DG_AGENT.ID） */
    private Long agentId;

    /** 收藏用户 ID（请求头 X-User-Id） */
    private String userId;

    /** 收藏时间 */
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
