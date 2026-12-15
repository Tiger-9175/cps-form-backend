package avicit.form.dataproduct.work.domain;

import java.util.Date;

/** 工作项（DP_WORK_ITEM），任务发布时按数据集版本样本生成。 */
public class DpWorkItem {

    private Long id;
    private Long taskId;
    private Long itemId;
    private Long itemVersionId;
    private Integer itemNo;
    private String assigneeId;
    private String assigneeName;
    private Integer annotatorSlot;
    private String status;
    private String draftJson;
    private Integer submitCount;
    private Long currentSubmissionId;
    private Date claimTime;
    private Date submitTime;
    private Date qcTime;
    private Date acceptTime;
    private Date createTime;
    /** 非表字段：当前提交结果 hash（发布物构建使用）。 */
    private String resultHash;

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

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getItemVersionId() {
        return itemVersionId;
    }

    public void setItemVersionId(Long itemVersionId) {
        this.itemVersionId = itemVersionId;
    }

    public Integer getItemNo() {
        return itemNo;
    }

    public void setItemNo(Integer itemNo) {
        this.itemNo = itemNo;
    }

    public String getAssigneeId() {
        return assigneeId;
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

    public Integer getAnnotatorSlot() {
        return annotatorSlot;
    }

    public void setAnnotatorSlot(Integer annotatorSlot) {
        this.annotatorSlot = annotatorSlot;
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

    public Integer getSubmitCount() {
        return submitCount;
    }

    public void setSubmitCount(Integer submitCount) {
        this.submitCount = submitCount;
    }

    public Long getCurrentSubmissionId() {
        return currentSubmissionId;
    }

    public void setCurrentSubmissionId(Long currentSubmissionId) {
        this.currentSubmissionId = currentSubmissionId;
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

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getResultHash() {
        return resultHash;
    }

    public void setResultHash(String resultHash) {
        this.resultHash = resultHash;
    }
}
