package avicit.form.dataproduct.work.dto;

import java.math.BigDecimal;

/** 任务创建请求。 */
public class DpTaskRequest {

    private String taskCode;
    private String taskName;
    private Long datasetId;
    private Long datasetVersionId;
    private Long templateId;
    private Long guidelineId;
    private String difficulty;
    private String description;
    private String requirement;
    private BigDecimal pricePerItem;
    private BigDecimal pointPerItem;
    private Long quotaPerUser;
    private String claimMode;
    private String reviewMode;
    private BigDecimal reviewPercent;
    private Integer minAnnotators;
    private String startTime;
    private String deadline;

    public String getTaskCode() {
        return taskCode;
    }

    public void setTaskCode(String taskCode) {
        this.taskCode = taskCode;
    }

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }

    public Long getDatasetId() {
        return datasetId;
    }

    public void setDatasetId(Long datasetId) {
        this.datasetId = datasetId;
    }

    public Long getDatasetVersionId() {
        return datasetVersionId;
    }

    public void setDatasetVersionId(Long datasetVersionId) {
        this.datasetVersionId = datasetVersionId;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public Long getGuidelineId() {
        return guidelineId;
    }

    public void setGuidelineId(Long guidelineId) {
        this.guidelineId = guidelineId;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRequirement() {
        return requirement;
    }

    public void setRequirement(String requirement) {
        this.requirement = requirement;
    }

    public BigDecimal getPricePerItem() {
        return pricePerItem;
    }

    public void setPricePerItem(BigDecimal pricePerItem) {
        this.pricePerItem = pricePerItem;
    }

    public BigDecimal getPointPerItem() {
        return pointPerItem;
    }

    public void setPointPerItem(BigDecimal pointPerItem) {
        this.pointPerItem = pointPerItem;
    }

    public Long getQuotaPerUser() {
        return quotaPerUser;
    }

    public void setQuotaPerUser(Long quotaPerUser) {
        this.quotaPerUser = quotaPerUser;
    }

    public String getClaimMode() {
        return claimMode;
    }

    public void setClaimMode(String claimMode) {
        this.claimMode = claimMode;
    }

    public String getReviewMode() {
        return reviewMode;
    }

    public void setReviewMode(String reviewMode) {
        this.reviewMode = reviewMode;
    }

    public BigDecimal getReviewPercent() {
        return reviewPercent;
    }

    public void setReviewPercent(BigDecimal reviewPercent) {
        this.reviewPercent = reviewPercent;
    }

    public Integer getMinAnnotators() {
        return minAnnotators;
    }

    public void setMinAnnotators(Integer minAnnotators) {
        this.minAnnotators = minAnnotators;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getDeadline() {
        return deadline;
    }

    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }
}
