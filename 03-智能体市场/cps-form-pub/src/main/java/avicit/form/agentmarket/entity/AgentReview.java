package avicit.form.agentmarket.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 智能体评分评论实体（对应表 DG_AGENT_REVIEW）
 *
 * <p>记录「用户 → 智能体」的评分（1~5 星）与评论内容，用于市场详情页的评分评论区。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
public class AgentReview implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 智能体 ID（关联 DG_AGENT.ID） */
    private Long agentId;

    /** 评价人 ID（请求头 X-User-Id） */
    private String userId;

    /** 评价人姓名/昵称 */
    private String userName;

    /** 评分 1~5 */
    private Integer rating;

    /** 评论内容（可空，允许只评分不评论） */
    private String content;

    /** 父评论 ID（回复时指向被回复的顶级评论；顶级评论为 null） */
    private Long parentId;

    /** 被回复对象 ID（回复某条回复时指向该回复；直接回复顶级评论为 null） */
    private Long replyTo;

    /** 被回复人姓名（冗余，避免联表，前端展示 @ 用） */
    private String replyToUserName;

    /** 交互数（该顶级评论收到的直接回复数），仅查询返回，不持久化 */
    private Integer replyCount;

    /** 评价时间 */
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAgentId() { return agentId; }
    public void setAgentId(Long agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public Long getReplyTo() { return replyTo; }
    public void setReplyTo(Long replyTo) { this.replyTo = replyTo; }

    public String getReplyToUserName() { return replyToUserName; }
    public void setReplyToUserName(String replyToUserName) { this.replyToUserName = replyToUserName; }

    public Integer getReplyCount() { return replyCount; }
    public void setReplyCount(Integer replyCount) { this.replyCount = replyCount; }
}
