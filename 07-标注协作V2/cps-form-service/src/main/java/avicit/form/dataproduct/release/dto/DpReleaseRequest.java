package avicit.form.dataproduct.release.dto;

/** 发布物构建请求：以任务下质检通过/验收通过的提交构建。 */
public class DpReleaseRequest {

    private String releaseCode;
    private String releaseName;
    /** TRAINING / KNOWLEDGE / EVAL */
    private String releaseType;
    private Long taskId;
    /** 切分比例，如 {"TRAIN":0.8,"VAL":0.1,"TEST":0.1}；为空则不切分。 */
    private String splitJson;

    public String getReleaseCode() {
        return releaseCode;
    }

    public void setReleaseCode(String releaseCode) {
        this.releaseCode = releaseCode;
    }

    public String getReleaseName() {
        return releaseName;
    }

    public void setReleaseName(String releaseName) {
        this.releaseName = releaseName;
    }

    public String getReleaseType() {
        return releaseType;
    }

    public void setReleaseType(String releaseType) {
        this.releaseType = releaseType;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getSplitJson() {
        return splitJson;
    }

    public void setSplitJson(String splitJson) {
        this.splitJson = splitJson;
    }
}
