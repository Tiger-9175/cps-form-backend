package avicit.form.chatbi.entity;

import java.util.Date;

/** 回答反馈：up=有用，down=不对；同一用户对同一消息只保留一条。 */
public class ChatBiFeedback {

    private Long id;
    private Long messageId;
    private String conversationId;
    private String userId;
    private String rating;
    private String commentText;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getRating() { return rating; }
    public void setRating(String rating) { this.rating = rating; }

    public String getCommentText() { return commentText; }
    public void setCommentText(String commentText) { this.commentText = commentText; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
