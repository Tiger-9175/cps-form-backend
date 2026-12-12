package avicit.form.annotation.dto;

/** 标注员工作负载。 */
public class WorkloadItem {

    private String assigneeId;
    private String assigneeName;
    private Integer claimed;
    private Integer submitted;
    private Integer approved;
    private Integer rejected;
    private Integer total;

    public String getAssigneeId() { return assigneeId; }
    public void setAssigneeId(String assigneeId) { this.assigneeId = assigneeId; }

    public String getAssigneeName() { return assigneeName; }
    public void setAssigneeName(String assigneeName) { this.assigneeName = assigneeName; }

    public Integer getClaimed() { return claimed; }
    public void setClaimed(Integer claimed) { this.claimed = claimed; }

    public Integer getSubmitted() { return submitted; }
    public void setSubmitted(Integer submitted) { this.submitted = submitted; }

    public Integer getApproved() { return approved; }
    public void setApproved(Integer approved) { this.approved = approved; }

    public Integer getRejected() { return rejected; }
    public void setRejected(Integer rejected) { this.rejected = rejected; }

    public Integer getTotal() { return total; }
    public void setTotal(Integer total) { this.total = total; }
}
