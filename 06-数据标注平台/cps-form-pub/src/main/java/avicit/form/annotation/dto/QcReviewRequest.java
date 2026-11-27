package avicit.form.annotation.dto;

import java.math.BigDecimal;

/** 质检裁决请求。 */
public class QcReviewRequest {

    /** PASS / REJECT */
    private String result;
    private BigDecimal score;
    private String issueType;
    private String remark;
    private Long timeCostMs;

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Long getTimeCostMs() { return timeCostMs; }
    public void setTimeCostMs(Long timeCostMs) { this.timeCostMs = timeCostMs; }
}
