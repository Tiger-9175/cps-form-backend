package avicit.form.dataproduct.work.domain;

import java.math.BigDecimal;
import java.util.Date;

/** 标注任务（DP_TASK）。 */
public class DpTask {

    private Long id;
    private String taskCode;
    private String taskName;
    private Long datasetId;
    private Long datasetVersionId;
    private Long templateId;
    private Integer templateVersion;
    private Long guidelineId;
    private String guidelineVersion;
    private String publisherId;
    private String publisherName;
    private String dataType;
    private String taskType;
    private String difficulty;
    private String description;
    private String requirement;
    private Long totalItems;
    private Long claimedItems;
    private Long submittedItems;
    private Long passedItems;
    private Long acceptedItems;
    private BigDecimal pricePerItem;
    private BigDecimal pointPerItem;
    private BigDecimal totalBudget;
    private Long quotaPerUser;
    private String claimMode;
    private String reviewMode;
    private BigDecimal reviewPercent;
    private Integer minAnnotators;
    private Date startTime;
    private Date deadline;
    private String status;
    private Date publishTime;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;
    /** 非表字段：数据集/模板名称。 */
    private String datasetName;
    private String templateName;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public Integer getTemplateVersion() {
        return templateVersion;
    }

    public void setTemplateVersion(Integer templateVersion) {
        this.templateVersion = templateVersion;
    }

    public Long getGuidelineId() {
        return guidelineId;
    }

    public void setGuidelineId(Long guidelineId) {
        this.guidelineId = guidelineId;
    }

    public String getGuidelineVersion() {
        return guidelineVersion;
    }

    public void setGuidelineVersion(String guidelineVersion) {
        this.guidelineVersion = guidelineVersion;
    }

    public String getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(String publisherId) {
        this.publisherId = publisherId;
    }

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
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

    public Long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(Long totalItems) {
        this.totalItems = totalItems;
    }

    public Long getClaimedItems() {
        return claimedItems;
    }

    public void setClaimedItems(Long claimedItems) {
        this.claimedItems = claimedItems;
    }

    public Long getSubmittedItems() {
        return submittedItems;
    }

    public void setSubmittedItems(Long submittedItems) {
        this.submittedItems = submittedItems;
    }

    public Long getPassedItems() {
        return passedItems;
    }

    public void setPassedItems(Long passedItems) {
        this.passedItems = passedItems;
    }

    public Long getAcceptedItems() {
        return acceptedItems;
    }

    public void setAcceptedItems(Long acceptedItems) {
        this.acceptedItems = acceptedItems;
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

    public BigDecimal getTotalBudget() {
        return totalBudget;
    }

    public void setTotalBudget(BigDecimal totalBudget) {
        this.totalBudget = totalBudget;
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

    public Date getStartTime() {
        return startTime;
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }

    public Date getDeadline() {
        return deadline;
    }

    public void setDeadline(Date deadline) {
        this.deadline = deadline;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Date getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(Date publishTime) {
        this.publishTime = publishTime;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(String updateBy) {
        this.updateBy = updateBy;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public String getDatasetName() {
        return datasetName;
    }

    public void setDatasetName(String datasetName) {
        this.datasetName = datasetName;
    }

    public String getTemplateName() {
        return templateName;
    }

    public void setTemplateName(String templateName) {
        this.templateName = templateName;
    }
}
