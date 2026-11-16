package avicit.form.datagovernance.dto;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 改进建议 VO
 */
public class ImprovementVO {

    private Long id;
    private String orgCode;
    private String dimCode;
    private String dimName;
    private Long snapshotId;
    private String title;
    private String description;
    private String suggestedAction;
    private String status;
    private String statusLabel;
    private String priority;
    private String assignee;
    private BigDecimal targetScore;
    private BigDecimal actualImprove;
    private String resolveNote;
    private String createTime;
    private String updateTime;
    private String resolveTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }
    public String getDimCode() { return dimCode; }
    public void setDimCode(String dimCode) { this.dimCode = dimCode; }
    public String getDimName() { return dimName; }
    public void setDimName(String dimName) { this.dimName = dimName; }
    public Long getSnapshotId() { return snapshotId; }
    public void setSnapshotId(Long snapshotId) { this.snapshotId = snapshotId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSuggestedAction() { return suggestedAction; }
    public void setSuggestedAction(String suggestedAction) { this.suggestedAction = suggestedAction; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStatusLabel() { return statusLabel; }
    public void setStatusLabel(String statusLabel) { this.statusLabel = statusLabel; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }
    public BigDecimal getTargetScore() { return targetScore; }
    public void setTargetScore(BigDecimal targetScore) { this.targetScore = targetScore; }
    public BigDecimal getActualImprove() { return actualImprove; }
    public void setActualImprove(BigDecimal actualImprove) { this.actualImprove = actualImprove; }
    public String getResolveNote() { return resolveNote; }
    public void setResolveNote(String resolveNote) { this.resolveNote = resolveNote; }
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
    public String getResolveTime() { return resolveTime; }
    public void setResolveTime(String resolveTime) { this.resolveTime = resolveTime; }
}
