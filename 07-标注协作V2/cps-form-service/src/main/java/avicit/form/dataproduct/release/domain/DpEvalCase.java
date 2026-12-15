package avicit.form.dataproduct.release.domain;

/** 评测用例（DP_EVAL_CASE）。 */
public class DpEvalCase {

    private Long id;
    private Long evalSetId;
    private String caseType;
    private Long datasetItemId;
    private String question;
    private String groundTruth;
    private String referenceAnswer;
    private String rubricJson;
    private String tags;
    private String difficulty;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEvalSetId() {
        return evalSetId;
    }

    public void setEvalSetId(Long evalSetId) {
        this.evalSetId = evalSetId;
    }

    public String getCaseType() {
        return caseType;
    }

    public void setCaseType(String caseType) {
        this.caseType = caseType;
    }

    public Long getDatasetItemId() {
        return datasetItemId;
    }

    public void setDatasetItemId(Long datasetItemId) {
        this.datasetItemId = datasetItemId;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getGroundTruth() {
        return groundTruth;
    }

    public void setGroundTruth(String groundTruth) {
        this.groundTruth = groundTruth;
    }

    public String getReferenceAnswer() {
        return referenceAnswer;
    }

    public void setReferenceAnswer(String referenceAnswer) {
        this.referenceAnswer = referenceAnswer;
    }

    public String getRubricJson() {
        return rubricJson;
    }

    public void setRubricJson(String rubricJson) {
        this.rubricJson = rubricJson;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }
}
