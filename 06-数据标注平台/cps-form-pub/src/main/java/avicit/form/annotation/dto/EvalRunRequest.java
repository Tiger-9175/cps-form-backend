package avicit.form.annotation.dto;

import java.math.BigDecimal;
import java.util.List;

/** 提交一次评测运行。 */
public class EvalRunRequest {

    private String runName;
    private String modelName;
    private String remark;
    private List<Item> results;

    public String getRunName() { return runName; }
    public void setRunName(String runName) { this.runName = runName; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<Item> getResults() { return results; }
    public void setResults(List<Item> results) { this.results = results; }

    /** 单条用例结果。 */
    public static class Item {
        private Long caseId;
        private Boolean passed;
        private BigDecimal score;
        private String remark;

        public Long getCaseId() { return caseId; }
        public void setCaseId(Long caseId) { this.caseId = caseId; }

        public Boolean getPassed() { return passed; }
        public void setPassed(Boolean passed) { this.passed = passed; }

        public BigDecimal getScore() { return score; }
        public void setScore(BigDecimal score) { this.score = score; }

        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
    }
}
