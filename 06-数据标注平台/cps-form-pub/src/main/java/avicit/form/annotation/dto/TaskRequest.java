package avicit.form.annotation.dto;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/** 任务创建/编辑请求。 */
public class TaskRequest {

    private String taskName;
    private Long templateId;
    private Long datasetId;
    /** 空表示取数据集全部样本 */
    private List<Long> itemIds;
    private String difficulty;
    private String description;
    private String requirement;
    private BigDecimal pricePerItem;
    private BigDecimal pointPerItem;
    private Integer quotaPerUser;
    private String claimMode;
    private Date startTime;
    private Date deadline;
    private String remark;

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }

    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }

    public List<Long> getItemIds() { return itemIds; }
    public void setItemIds(List<Long> itemIds) { this.itemIds = itemIds; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getRequirement() { return requirement; }
    public void setRequirement(String requirement) { this.requirement = requirement; }

    public BigDecimal getPricePerItem() { return pricePerItem; }
    public void setPricePerItem(BigDecimal pricePerItem) { this.pricePerItem = pricePerItem; }

    public BigDecimal getPointPerItem() { return pointPerItem; }
    public void setPointPerItem(BigDecimal pointPerItem) { this.pointPerItem = pointPerItem; }

    public Integer getQuotaPerUser() { return quotaPerUser; }
    public void setQuotaPerUser(Integer quotaPerUser) { this.quotaPerUser = quotaPerUser; }

    public String getClaimMode() { return claimMode; }
    public void setClaimMode(String claimMode) { this.claimMode = claimMode; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getDeadline() { return deadline; }
    public void setDeadline(Date deadline) { this.deadline = deadline; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
