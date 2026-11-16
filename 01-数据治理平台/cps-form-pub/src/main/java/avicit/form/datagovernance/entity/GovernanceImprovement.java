package avicit.form.datagovernance.entity;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 治理评分改进建议实体（V2.0）
 * <p>
 * 低分维度（维度分 &lt; 70）自动生成改进建议。
 * 责任人（ASSIGNEE）自动从 TABLE_BUSINESS_META.OWNER_USER 获取。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.5.0
 */
public class GovernanceImprovement {

    private Long id;
    /** 组织编码 */
    private String orgCode;
    /** 维度编码 */
    private String dimCode;
    /** 关联快照ID（可空） */
    private Long snapshotId;
    /** 建议标题 */
    private String title;
    /** 详细描述 */
    private String description;
    /** 建议措施 */
    private String suggestedAction;
    /** 状态：OPEN/IN_PROGRESS/RESOLVED/CLOSED/DISMISSED */
    private String status;
    /** 优先级：HIGH/MEDIUM/LOW */
    private String priority;
    /** 责任人（自动填入） */
    private String assignee;
    /** 目标分数提升 */
    private BigDecimal targetScore;
    /** 实际提升分 */
    private BigDecimal actualImprove;
    /** 解决说明 */
    private String resolveNote;
    private Date createTime;
    private Date updateTime;
    private Date resolveTime;

    // ==================== Getter/Setter ====================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }

    public String getDimCode() { return dimCode; }
    public void setDimCode(String dimCode) { this.dimCode = dimCode; }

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

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    public Date getResolveTime() { return resolveTime; }
    public void setResolveTime(Date resolveTime) { this.resolveTime = resolveTime; }
}
