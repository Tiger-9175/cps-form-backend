package avicit.form.dataproduct.governance.dto;

/** 反馈分诊请求：定根因、入聚类、转补标任务。 */
public class DpFeedbackTriageRequest {

    /** 根因，如 LABEL_ERROR / DATA_GAP / MODEL / PROMPT / RAG */
    private String rootCause;
    private Long clusterId;
    private Long linkedTaskId;
    private String remark;

    public String getRootCause() {
        return rootCause;
    }

    public void setRootCause(String rootCause) {
        this.rootCause = rootCause;
    }

    public Long getClusterId() {
        return clusterId;
    }

    public void setClusterId(Long clusterId) {
        this.clusterId = clusterId;
    }

    public Long getLinkedTaskId() {
        return linkedTaskId;
    }

    public void setLinkedTaskId(Long linkedTaskId) {
        this.linkedTaskId = linkedTaskId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
