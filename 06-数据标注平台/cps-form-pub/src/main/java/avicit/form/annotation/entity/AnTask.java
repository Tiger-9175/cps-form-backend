package avicit.form.annotation.entity;

import java.math.BigDecimal;
import java.util.Date;

/** 标注任务（AN_TASK）。 */
public class AnTask {

    private Long id;
    private String taskCode;
    private String taskName;
    private Long templateId;
    private Long datasetId;
    private Integer datasetVersion;
    private String publisherId;
    private String publisherName;
    private String dataType;
    private String taskType;
    private String difficulty;
    private String description;
    private String requirement;
    private Long totalItems;
    private Long claimedItems;
    private Long doneItems;
    private Long passedItems;
    private BigDecimal pricePerItem;
    private BigDecimal pointPerItem;
    private BigDecimal totalBudget;
    private Integer quotaPerUser;
    private String claimMode;
    private Date startTime;
    private Date deadline;
    private String status;
    private Date publishTime;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;
    private String remark;

    /** 只读扩展：列表展示用 */
    private String templateName;
    private String datasetName;
    private Long remainItems;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTaskCode() { return taskCode; }
    public void setTaskCode(String taskCode) { this.taskCode = taskCode; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }

    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }

    public Integer getDatasetVersion() { return datasetVersion; }
    public void setDatasetVersion(Integer datasetVersion) { this.datasetVersion = datasetVersion; }

    public String getPublisherId() { return publisherId; }
    public void setPublisherId(String publisherId) { this.publisherId = publisherId; }

    public String getPublisherName() { return publisherName; }
    public void setPublisherName(String publisherName) { this.publisherName = publisherName; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getRequirement() { return requirement; }
    public void setRequirement(String requirement) { this.requirement = requirement; }

    public Long getTotalItems() { return totalItems; }
    public void setTotalItems(Long totalItems) { this.totalItems = totalItems; }

    public Long getClaimedItems() { return claimedItems; }
    public void setClaimedItems(Long claimedItems) { this.claimedItems = claimedItems; }

    public Long getDoneItems() { return doneItems; }
    public void setDoneItems(Long doneItems) { this.doneItems = doneItems; }

    public Long getPassedItems() { return passedItems; }
    public void setPassedItems(Long passedItems) { this.passedItems = passedItems; }

    public BigDecimal getPricePerItem() { return pricePerItem; }
    public void setPricePerItem(BigDecimal pricePerItem) { this.pricePerItem = pricePerItem; }

    public BigDecimal getPointPerItem() { return pointPerItem; }
    public void setPointPerItem(BigDecimal pointPerItem) { this.pointPerItem = pointPerItem; }

    public BigDecimal getTotalBudget() { return totalBudget; }
    public void setTotalBudget(BigDecimal totalBudget) { this.totalBudget = totalBudget; }

    public Integer getQuotaPerUser() { return quotaPerUser; }
    public void setQuotaPerUser(Integer quotaPerUser) { this.quotaPerUser = quotaPerUser; }

    public String getClaimMode() { return claimMode; }
    public void setClaimMode(String claimMode) { this.claimMode = claimMode; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getDeadline() { return deadline; }
    public void setDeadline(Date deadline) { this.deadline = deadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Date getPublishTime() { return publishTime; }
    public void setPublishTime(Date publishTime) { this.publishTime = publishTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getDatasetName() { return datasetName; }
    public void setDatasetName(String datasetName) { this.datasetName = datasetName; }

    public Long getRemainItems() { return remainItems; }
    public void setRemainItems(Long remainItems) { this.remainItems = remainItems; }
}
