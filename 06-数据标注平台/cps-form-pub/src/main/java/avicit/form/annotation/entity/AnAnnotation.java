package avicit.form.annotation.entity;

import java.util.Date;

/** 标注结果版本（AN_ANNOTATION）：每次提交一版，驳回返修不覆盖历史。 */
public class AnAnnotation {

    private Long id;
    private Long taskItemId;
    private Integer versionNo;
    private String resultJson;
    private String submitBy;
    private Date submitTime;
    private String status;
    private String qcRemark;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTaskItemId() { return taskItemId; }
    public void setTaskItemId(Long taskItemId) { this.taskItemId = taskItemId; }

    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }

    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }

    public String getSubmitBy() { return submitBy; }
    public void setSubmitBy(String submitBy) { this.submitBy = submitBy; }

    public Date getSubmitTime() { return submitTime; }
    public void setSubmitTime(Date submitTime) { this.submitTime = submitTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getQcRemark() { return qcRemark; }
    public void setQcRemark(String qcRemark) { this.qcRemark = qcRemark; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
