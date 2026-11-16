package avicit.form.chatbi.entity;

import java.util.Date;

/** 智能问数消息：用户问题或助手结果（结果以 JSON 快照保存）。 */
public class ChatBiMessage {

    private Long id;
    private String conversationId;
    private String role;
    private String content;
    private String resultJson;
    private String status;
    private Long costMs;
    private Integer sortNo;
    private Date createTime;
    /** 当前用户对该条回答的反馈：up/down（非表字段）。 */
    private String feedbackRating;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getCostMs() { return costMs; }
    public void setCostMs(Long costMs) { this.costMs = costMs; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public String getFeedbackRating() { return feedbackRating; }
    public void setFeedbackRating(String feedbackRating) { this.feedbackRating = feedbackRating; }
}
