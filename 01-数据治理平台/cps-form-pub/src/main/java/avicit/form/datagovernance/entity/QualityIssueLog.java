package avicit.form.datagovernance.entity;

/**
 * 质量问题流转/整改日志实体 (QUALITY_ISSUE_LOG)
 *
 * <p>记录问题从发现到闭环的全过程动作，用于审计与追溯：
 * 自动定级、状态流转、派单、脚本生成/审批/执行、工单反馈、复检。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
public class QualityIssueLog {

    /** 主键 */
    private Long id;
    /** 问题 ID（组级动作可为空） */
    private Long issueId;
    /** 问题族编号 */
    private String issueGroupId;
    /** 根因键 */
    private String rootCauseKey;
    /** 动作类型：AUTO_TRIAGE / STATUS_CHANGE / ASSIGN / SCRIPT_GEN / SCRIPT_APPROVE / SCRIPT_EXECUTE / ORDER_CREATE / ORDER_FEEDBACK / RECHECK */
    private String actionType;
    /** 原状态 */
    private String fromStatus;
    /** 新状态 */
    private String toStatus;
    /** 操作人 */
    private String operator;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getIssueId() { return issueId; }
    public void setIssueId(Long issueId) { this.issueId = issueId; }

    public String getIssueGroupId() { return issueGroupId; }
    public void setIssueGroupId(String issueGroupId) { this.issueGroupId = issueGroupId; }

    public String getRootCauseKey() { return rootCauseKey; }
    public void setRootCauseKey(String rootCauseKey) { this.rootCauseKey = rootCauseKey; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getFromStatus() { return fromStatus; }
    public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }

    public String getToStatus() { return toStatus; }
    public void setToStatus(String toStatus) { this.toStatus = toStatus; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
