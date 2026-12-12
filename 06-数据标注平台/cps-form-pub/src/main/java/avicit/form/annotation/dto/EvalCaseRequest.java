package avicit.form.annotation.dto;

/** 评测用例请求（支持批量提交）。 */
public class EvalCaseRequest {

    private Long datasetItemId;
    private String question;
    private String groundTruth;
    private String tags;
    private String difficulty;

    public Long getDatasetItemId() { return datasetItemId; }
    public void setDatasetItemId(Long datasetItemId) { this.datasetItemId = datasetItemId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getGroundTruth() { return groundTruth; }
    public void setGroundTruth(String groundTruth) { this.groundTruth = groundTruth; }

    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
}
