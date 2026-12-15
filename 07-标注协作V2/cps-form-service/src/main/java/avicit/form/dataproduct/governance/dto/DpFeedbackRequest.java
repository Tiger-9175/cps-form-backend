package avicit.form.dataproduct.governance.dto;

/** 反馈创建/更新请求。 */
public class DpFeedbackRequest {

    private String title;
    private String content;
    /** AGENT / CHATBI / RAG / USER */
    private String sourceType;
    private String sourceRef;
    /** LOW / NORMAL / HIGH */
    private String severity;
    private Long releaseId;
    private Long datasetId;
    private Long workItemId;
    private Long evalCaseId;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getSourceRef() {
        return sourceRef;
    }

    public void setSourceRef(String sourceRef) {
        this.sourceRef = sourceRef;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public Long getReleaseId() {
        return releaseId;
    }

    public void setReleaseId(Long releaseId) {
        this.releaseId = releaseId;
    }

    public Long getDatasetId() {
        return datasetId;
    }

    public void setDatasetId(Long datasetId) {
        this.datasetId = datasetId;
    }

    public Long getWorkItemId() {
        return workItemId;
    }

    public void setWorkItemId(Long workItemId) {
        this.workItemId = workItemId;
    }

    public Long getEvalCaseId() {
        return evalCaseId;
    }

    public void setEvalCaseId(Long evalCaseId) {
        this.evalCaseId = evalCaseId;
    }
}
