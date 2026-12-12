package avicit.form.annotation.entity;

import java.math.BigDecimal;
import java.util.Date;

/** 逐用例评测结果（AN_EVAL_RESULT）。 */
public class AnEvalResult {

    private Long id;
    private Long runId;
    private Long evalSetId;
    private Long caseId;
    private String passed;
    private BigDecimal score;
    private String remark;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }

    public Long getEvalSetId() { return evalSetId; }
    public void setEvalSetId(Long evalSetId) { this.evalSetId = evalSetId; }

    public Long getCaseId() { return caseId; }
    public void setCaseId(Long caseId) { this.caseId = caseId; }

    public String getPassed() { return passed; }
    public void setPassed(String passed) { this.passed = passed; }

    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
