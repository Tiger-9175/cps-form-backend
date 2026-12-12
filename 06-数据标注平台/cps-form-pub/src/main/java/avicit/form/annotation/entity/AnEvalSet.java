package avicit.form.annotation.entity;

import java.util.Date;

/** 评测集（AN_EVAL_SET）。 */
public class AnEvalSet {

    private Long id;
    private Long releaseId;
    private String evalCode;
    private String evalName;
    private String evalType;
    private String metricJson;
    private String status;
    private String createBy;
    private Date createTime;
    private String remark;
    /** 只读联查：用例数 */
    private Integer caseCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReleaseId() { return releaseId; }
    public void setReleaseId(Long releaseId) { this.releaseId = releaseId; }

    public String getEvalCode() { return evalCode; }
    public void setEvalCode(String evalCode) { this.evalCode = evalCode; }

    public String getEvalName() { return evalName; }
    public void setEvalName(String evalName) { this.evalName = evalName; }

    public String getEvalType() { return evalType; }
    public void setEvalType(String evalType) { this.evalType = evalType; }

    public String getMetricJson() { return metricJson; }
    public void setMetricJson(String metricJson) { this.metricJson = metricJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Integer getCaseCount() { return caseCount; }
    public void setCaseCount(Integer caseCount) { this.caseCount = caseCount; }
}
