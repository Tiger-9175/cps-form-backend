package avicit.form.annotation.entity;

import java.math.BigDecimal;
import java.util.Date;

/** 质检记录（AN_QC_RECORD）。 */
public class AnQcRecord {

    private Long id;
    private Long taskId;
    private Long taskItemId;
    private String qcUserId;
    private String qcUserName;
    private String qcResult;
    private BigDecimal score;
    private String issueType;
    private String remark;
    private Long timeCostMs;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public Long getTaskItemId() { return taskItemId; }
    public void setTaskItemId(Long taskItemId) { this.taskItemId = taskItemId; }

    public String getQcUserId() { return qcUserId; }
    public void setQcUserId(String qcUserId) { this.qcUserId = qcUserId; }

    public String getQcUserName() { return qcUserName; }
    public void setQcUserName(String qcUserName) { this.qcUserName = qcUserName; }

    public String getQcResult() { return qcResult; }
    public void setQcResult(String qcResult) { this.qcResult = qcResult; }

    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Long getTimeCostMs() { return timeCostMs; }
    public void setTimeCostMs(Long timeCostMs) { this.timeCostMs = timeCostMs; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
