package avicit.form.dataproduct.work.dto;

import java.util.Date;

/** 工作项视图：工作项 + 任务 + 样本 + 当前提交。 */
public class DpWorkItemView {

    private Long id;
    private Long taskId;
    private String taskCode;
    private String taskName;
    private Long itemId;
    private Integer itemNo;
    private String itemKey;
    private String content;
    private String fileName;
    private String fileUrl;
    private String mimeType;
    private String dataType;
    private String taskType;
    private Long itemVersionId;
    private Integer annotatorSlot;
    private String assigneeId;
    private String assigneeName;
    private String status;
    private String draftJson;
    private Long currentSubmissionId;
    private String resultJson;
    private String resultHash;
    private Integer submitCount;
    private Date claimTime;
    private Date submitTime;
    private Date qcTime;
    private Date acceptTime;
    private String qcRemark;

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

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Integer getItemNo() {
        return itemNo;
    }

    public void setItemNo(Integer itemNo) {
        this.itemNo = itemNo;
    }

    public String getItemKey() {
        return itemKey;
    }

    public void setItemKey(String itemKey) {
        this.itemKey = itemKey;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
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

    public Long getItemVersionId() {
        return itemVersionId;
    }

    public void setItemVersionId(Long itemVersionId) {
        this.itemVersionId = itemVersionId;
    }

    public Integer getAnnotatorSlot() {
        return annotatorSlot;
    }

    public void setAnnotatorSlot(Integer annotatorSlot) {
        this.annotatorSlot = annotatorSlot;
    }

    public String getAssigneeId() {        return assigneeId;
    }

    public void setAssigneeId(String assigneeId) {
        this.assigneeId = assigneeId;
    }

    public String getAssigneeName() {
        return assigneeName;
    }

    public void setAssigneeName(String assigneeName) {
        this.assigneeName = assigneeName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDraftJson() {
        return draftJson;
    }

    public void setDraftJson(String draftJson) {
        this.draftJson = draftJson;
    }

    public Long getCurrentSubmissionId() {
        return currentSubmissionId;
    }

    public void setCurrentSubmissionId(Long currentSubmissionId) {
        this.currentSubmissionId = currentSubmissionId;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public String getResultHash() {
        return resultHash;
    }

    public void setResultHash(String resultHash) {
        this.resultHash = resultHash;
    }

    public Integer getSubmitCount() {
        return submitCount;
    }

    public void setSubmitCount(Integer submitCount) {
        this.submitCount = submitCount;
    }

    public Date getClaimTime() {
        return claimTime;
    }

    public void setClaimTime(Date claimTime) {
        this.claimTime = claimTime;
    }

    public Date getSubmitTime() {
        return submitTime;
    }

    public void setSubmitTime(Date submitTime) {
        this.submitTime = submitTime;
    }

    public Date getQcTime() {
        return qcTime;
    }

    public void setQcTime(Date qcTime) {
        this.qcTime = qcTime;
    }

    public Date getAcceptTime() {
        return acceptTime;
    }

    public void setAcceptTime(Date acceptTime) {
        this.acceptTime = acceptTime;
    }

    public String getQcRemark() {
        return qcRemark;
    }

    public void setQcRemark(String qcRemark) {
        this.qcRemark = qcRemark;
    }
}
