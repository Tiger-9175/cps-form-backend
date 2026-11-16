package avicit.form.chatbi.dto;

/** Bad Case 转入的金句回归用例。 */
public class ChatBiGoldenCase {

    private Long id;
    private Long feedbackId;
    private String question;
    private String expectedNote;
    private String expectedOperator;
    private String expectedRows;
    private String expectedColumns;
    private String setupQuestions;
    private String source;
    private String status;
    private String active;
    private String createdBy;
    private String createTime;
    private String updatedBy;
    private String updateTime;
    private String lastRunStatus;
    private String lastRunNote;
    private String lastRunTime;
    private Long lastRunRows;
    private String lastRunHitMode;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFeedbackId() { return feedbackId; }
    public void setFeedbackId(Long feedbackId) { this.feedbackId = feedbackId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getExpectedNote() { return expectedNote; }
    public void setExpectedNote(String expectedNote) { this.expectedNote = expectedNote; }

    public String getExpectedOperator() { return expectedOperator; }
    public void setExpectedOperator(String expectedOperator) { this.expectedOperator = expectedOperator; }

    public String getExpectedRows() { return expectedRows; }
    public void setExpectedRows(String expectedRows) { this.expectedRows = expectedRows; }

    public String getExpectedColumns() { return expectedColumns; }
    public void setExpectedColumns(String expectedColumns) { this.expectedColumns = expectedColumns; }

    public String getSetupQuestions() { return setupQuestions; }
    public void setSetupQuestions(String setupQuestions) { this.setupQuestions = setupQuestions; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getActive() { return active; }
    public void setActive(String active) { this.active = active; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getLastRunStatus() { return lastRunStatus; }
    public void setLastRunStatus(String lastRunStatus) { this.lastRunStatus = lastRunStatus; }

    public String getLastRunNote() { return lastRunNote; }
    public void setLastRunNote(String lastRunNote) { this.lastRunNote = lastRunNote; }

    public String getLastRunTime() { return lastRunTime; }
    public void setLastRunTime(String lastRunTime) { this.lastRunTime = lastRunTime; }

    public Long getLastRunRows() { return lastRunRows; }
    public void setLastRunRows(Long lastRunRows) { this.lastRunRows = lastRunRows; }

    public String getLastRunHitMode() { return lastRunHitMode; }
    public void setLastRunHitMode(String lastRunHitMode) { this.lastRunHitMode = lastRunHitMode; }
}
