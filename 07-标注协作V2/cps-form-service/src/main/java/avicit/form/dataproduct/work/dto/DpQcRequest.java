package avicit.form.dataproduct.work.dto;

import java.math.BigDecimal;

/** 质检提交请求。 */
public class DpQcRequest {

    /** PASS / REJECT */
    private String result;
    private BigDecimal score;
    private String issueType;
    private String remark;

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getIssueType() {
        return issueType;
    }

    public void setIssueType(String issueType) {
        this.issueType = issueType;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
