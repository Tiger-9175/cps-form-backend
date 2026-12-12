package avicit.form.annotation.entity;

import java.math.BigDecimal;
import java.util.Date;

/** 评测运行（AN_EVAL_RUN）。 */
public class AnEvalRun {

    private Long id;
    private Long evalSetId;
    private String runCode;
    private String runName;
    private String modelName;
    private Integer totalCases;
    private Integer passedCases;
    private BigDecimal passRate;
    private BigDecimal avgScore;
    private String status;
    private String createBy;
    private Date createTime;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEvalSetId() { return evalSetId; }
    public void setEvalSetId(Long evalSetId) { this.evalSetId = evalSetId; }

    public String getRunCode() { return runCode; }
    public void setRunCode(String runCode) { this.runCode = runCode; }

    public String getRunName() { return runName; }
    public void setRunName(String runName) { this.runName = runName; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public Integer getTotalCases() { return totalCases; }
    public void setTotalCases(Integer totalCases) { this.totalCases = totalCases; }

    public Integer getPassedCases() { return passedCases; }
    public void setPassedCases(Integer passedCases) { this.passedCases = passedCases; }

    public BigDecimal getPassRate() { return passRate; }
    public void setPassRate(BigDecimal passRate) { this.passRate = passRate; }

    public BigDecimal getAvgScore() { return avgScore; }
    public void setAvgScore(BigDecimal avgScore) { this.avgScore = avgScore; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
