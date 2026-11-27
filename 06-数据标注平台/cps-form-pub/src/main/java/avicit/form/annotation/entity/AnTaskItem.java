package avicit.form.annotation.entity;

import java.math.BigDecimal;
import java.util.Date;

/** 任务包（AN_TASK_ITEM）：任务 × 样本的工作单元。 */
public class AnTaskItem {

    private Long id;
    private Long taskId;
    private Long datasetItemId;
    private Integer itemNo;
    private String assigneeId;
    private String assigneeName;
    private String status;
    private String draftJson;
    private String resultJson;
    private Integer submitCount;
    private Date claimTime;
    private Date submitTime;
    private Date acceptTime;
    private String qcUserId;
    private String qcUserName;
    private Date qcTime;
    private String qcRemark;
    private BigDecimal qcScore;
    private BigDecimal priceAmount;
    private BigDecimal pointAmount;
    private Long settlementId;
    private Integer versionNo;
    private Date createTime;
    private Date updateTime;

    /** 只读扩展：工作台/质检/列表联查字段 */
    private String taskName;
    private String taskCode;
    private String dataType;
    private String taskType;
    private String difficulty;
    private String requirement;
    private Long templateId;
    private String templateName;
    private String schemaJson;
    private Date deadline;
    private String fileName;
    private String fileUrl;
    private String mimeType;
    private String content;
    private String metaJson;
    private Integer width;
    private Integer height;
    private Long durationMs;
    private String datasetName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public Long getDatasetItemId() { return datasetItemId; }
    public void setDatasetItemId(Long datasetItemId) { this.datasetItemId = datasetItemId; }

    public Integer getItemNo() { return itemNo; }
    public void setItemNo(Integer itemNo) { this.itemNo = itemNo; }

    public String getAssigneeId() { return assigneeId; }
    public void setAssigneeId(String assigneeId) { this.assigneeId = assigneeId; }

    public String getAssigneeName() { return assigneeName; }
    public void setAssigneeName(String assigneeName) { this.assigneeName = assigneeName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDraftJson() { return draftJson; }
    public void setDraftJson(String draftJson) { this.draftJson = draftJson; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public Integer getSubmitCount() { return submitCount; }
    public void setSubmitCount(Integer submitCount) { this.submitCount = submitCount; }

    public Date getClaimTime() { return claimTime; }
    public void setClaimTime(Date claimTime) { this.claimTime = claimTime; }

    public Date getSubmitTime() { return submitTime; }
    public void setSubmitTime(Date submitTime) { this.submitTime = submitTime; }

    public Date getAcceptTime() { return acceptTime; }
    public void setAcceptTime(Date acceptTime) { this.acceptTime = acceptTime; }

    public String getQcUserId() { return qcUserId; }
    public void setQcUserId(String qcUserId) { this.qcUserId = qcUserId; }

    public String getQcUserName() { return qcUserName; }
    public void setQcUserName(String qcUserName) { this.qcUserName = qcUserName; }

    public Date getQcTime() { return qcTime; }
    public void setQcTime(Date qcTime) { this.qcTime = qcTime; }

    public String getQcRemark() { return qcRemark; }
    public void setQcRemark(String qcRemark) { this.qcRemark = qcRemark; }

    public BigDecimal getQcScore() { return qcScore; }
    public void setQcScore(BigDecimal qcScore) { this.qcScore = qcScore; }

    public BigDecimal getPriceAmount() { return priceAmount; }
    public void setPriceAmount(BigDecimal priceAmount) { this.priceAmount = priceAmount; }

    public BigDecimal getPointAmount() { return pointAmount; }
    public void setPointAmount(BigDecimal pointAmount) { this.pointAmount = pointAmount; }

    public Long getSettlementId() { return settlementId; }
    public void setSettlementId(Long settlementId) { this.settlementId = settlementId; }

    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getTaskCode() { return taskCode; }
    public void setTaskCode(String taskCode) { this.taskCode = taskCode; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getRequirement() { return requirement; }
    public void setRequirement(String requirement) { this.requirement = requirement; }

    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getSchemaJson() { return schemaJson; }
    public void setSchemaJson(String schemaJson) { this.schemaJson = schemaJson; }

    public Date getDeadline() { return deadline; }
    public void setDeadline(Date deadline) { this.deadline = deadline; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getMetaJson() { return metaJson; }
    public void setMetaJson(String metaJson) { this.metaJson = metaJson; }

    public Integer getWidth() { return width; }
    public void setWidth(Integer width) { this.width = width; }

    public Integer getHeight() { return height; }
    public void setHeight(Integer height) { this.height = height; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public String getDatasetName() { return datasetName; }
    public void setDatasetName(String datasetName) { this.datasetName = datasetName; }
}
