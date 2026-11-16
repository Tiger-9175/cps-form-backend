package avicit.form.agentmarket.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 智能体评分评论入参。
 *
 * <p>提交评分（1~5 星）与可选评论内容；{@code userName} 可选，为空时后端以当前用户 ID 兜底。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
public class AgentReviewRequest {

    /** 评分 1~5（顶级评论必填；回复时可空） */
    @Min(value = 0, message = "评分不能小于 0")
    @Max(value = 5, message = "评分最高 5 分")
    private Integer rating;

    /** 评论内容（可空，允许只评分不评论） */
    private String content;

    /** 评价人姓名/昵称（可选，为空时后端用当前用户 ID 兜底） */
    private String userName;

    /** 父评论 ID（回复时传入被回复的顶级评论 ID；顶级评论为 null） */
    private Long parentId;

    /** 被回复对象 ID（回复某条回复时传入该回复 ID；直接回复顶级评论为 null） */
    private Long replyTo;

    /** 被回复人姓名（回复某条回复时传入，冗余存储供前端展示 @） */
    private String replyToUserName;

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public Long getReplyTo() { return replyTo; }
    public void setReplyTo(Long replyTo) { this.replyTo = replyTo; }

    public String getReplyToUserName() { return replyToUserName; }
    public void setReplyToUserName(String replyToUserName) { this.replyToUserName = replyToUserName; }
}
