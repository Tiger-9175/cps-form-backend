package avicit.form.chatbi.dto;

/** Bad Case 管理视图：反馈 + 对应用户问题/回答。 */
public class ChatBiBadCase {

    private Long id;
    private Long messageId;
    private String conversationId;
    private String userId;
    private String rating;
    private String commentText;
    private String createTime;
    private String status;
    private String handledBy;
    private String goldenFlag;
    private String rootCause;
    private String assignee;
    private String dueTime;
    private String resolvedTime;
    private String question;
    private String answer;
    private String resultJson;
    /** 关联路由/状态信息，便于 Bad Case 复盘。 */
    private Long routeLogId;
    private String selectedMetric;
    private String metricVersion;
    private String hitMode;
    private String confidence;
    private String lastPlanJson;
    private String failureType;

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

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getHandledBy() { return handledBy; }
    public void setHandledBy(String handledBy) { this.handledBy = handledBy; }

    public String getGoldenFlag() { return goldenFlag; }
    public void setGoldenFlag(String goldenFlag) { this.goldenFlag = goldenFlag; }

    public String getRootCause() { return rootCause; }
    public void setRootCause(String rootCause) { this.rootCause = rootCause; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getDueTime() { return dueTime; }
    public void setDueTime(String dueTime) { this.dueTime = dueTime; }

    public String getResolvedTime() { return resolvedTime; }
    public void setResolvedTime(String resolvedTime) { this.resolvedTime = resolvedTime; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public Long getRouteLogId() { return routeLogId; }
    public void setRouteLogId(Long routeLogId) { this.routeLogId = routeLogId; }

    public String getSelectedMetric() { return selectedMetric; }
    public void setSelectedMetric(String selectedMetric) { this.selectedMetric = selectedMetric; }

    public String getMetricVersion() { return metricVersion; }
    public void setMetricVersion(String metricVersion) { this.metricVersion = metricVersion; }

    public String getHitMode() { return hitMode; }
    public void setHitMode(String hitMode) { this.hitMode = hitMode; }

    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }

    public String getLastPlanJson() { return lastPlanJson; }
    public void setLastPlanJson(String lastPlanJson) { this.lastPlanJson = lastPlanJson; }

    public String getFailureType() { return failureType; }
    public void setFailureType(String failureType) { this.failureType = failureType; }
}
