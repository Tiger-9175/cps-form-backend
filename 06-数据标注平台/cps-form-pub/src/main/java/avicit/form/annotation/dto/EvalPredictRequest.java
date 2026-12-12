package avicit.form.annotation.dto;

import java.util.List;

/** 提交模型预测答案，由平台自动评分。 */
public class EvalPredictRequest {

    private String runName;
    private String modelName;
    private String remark;
    private List<Item> predictions;

    public String getRunName() { return runName; }
    public void setRunName(String runName) { this.runName = runName; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<Item> getPredictions() { return predictions; }
    public void setPredictions(List<Item> predictions) { this.predictions = predictions; }

    public static class Item {
        private Long caseId;
        private String answer;

        public Long getCaseId() { return caseId; }
        public void setCaseId(Long caseId) { this.caseId = caseId; }

        public String getAnswer() { return answer; }
        public void setAnswer(String answer) { this.answer = answer; }
    }
}
