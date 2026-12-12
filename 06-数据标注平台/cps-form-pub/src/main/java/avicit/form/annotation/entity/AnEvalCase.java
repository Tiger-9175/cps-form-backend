package avicit.form.annotation.entity;

import java.util.Date;

/** 评测用例（AN_EVAL_CASE）。 */
public class AnEvalCase {

    private Long id;
    private Long evalSetId;
    private Long datasetItemId;
    private String question;
    private String groundTruth;
    private String tags;
    private String difficulty;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEvalSetId() { return evalSetId; }
    public void setEvalSetId(Long evalSetId) { this.evalSetId = evalSetId; }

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

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
