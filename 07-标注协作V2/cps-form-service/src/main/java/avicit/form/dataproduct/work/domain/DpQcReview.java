package avicit.form.dataproduct.work.domain;

import java.math.BigDecimal;

/** 质检记录（DP_QC_REVIEW）。 */
public class DpQcReview {

    private Long id;
    private Long taskId;
    private Long workItemId;
    private Long submissionId;
    private String reviewType;
    private String qcUserId;
    private String qcUserName;
    private String qcResult;
    private BigDecimal score;
    private String issueType;
    private String remark;
    private Long timeCostMs;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Long getWorkItemId() {
        return workItemId;
    }

    public void setWorkItemId(Long workItemId) {
        this.workItemId = workItemId;
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public String getReviewType() {
        return reviewType;
    }

    public void setReviewType(String reviewType) {
        this.reviewType = reviewType;
    }

    public String getQcUserId() {
        return qcUserId;
    }

    public void setQcUserId(String qcUserId) {
        this.qcUserId = qcUserId;
    }

    public String getQcUserName() {
        return qcUserName;
    }

    public void setQcUserName(String qcUserName) {
        this.qcUserName = qcUserName;
    }

    public String getQcResult() {
        return qcResult;
    }

    public void setQcResult(String qcResult) {
        this.qcResult = qcResult;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getIssueType() {
        return issueType;
    }

    public void setIssueType(String issueType) {
        this.issueType = issueType;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Long getTimeCostMs() {
        return timeCostMs;
    }

    public void setTimeCostMs(Long timeCostMs) {
        this.timeCostMs = timeCostMs;
    }
}
