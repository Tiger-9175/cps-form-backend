package avicit.form.annotation.dto;

/** 发布物内的标注结果快照：任务包与结果 JSON。 */
public class ReleaseResultDetail {

    private Long datasetItemId;
    private String resultJson;
    private String taskType;

    public Long getDatasetItemId() { return datasetItemId; }
    public void setDatasetItemId(Long datasetItemId) { this.datasetItemId = datasetItemId; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
}
