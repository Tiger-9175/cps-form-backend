package avicit.form.datagovernance.dto;

/**
 * 改进建议更新请求 DTO
 *
 * <p>用于 PUT /api/form/governance-score/improvements/{id} 端点的请求体。</p>
 *
 * <p>当前 Service 层 updateImprovement 方法仍接收 (Long, Map)，Controller 内将本 DTO
 * 转为 Map 透传，id 来自 path 参数。所有字段均为可选，便于增量更新。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ImprovementUpdateRequest {

    /** 状态（PENDING/IN_PROGRESS/COMPLETED），可选 */
    private String status;
    /** 进度百分比（0-100），可选 */
    private Integer progress;
    /** 负责人，可选 */
    private String assignee;
    /** 备注，可选 */
    private String remark;
    /** 计划完成日期（YYYY-MM-DD），可选 */
    private String plannedFinishDate;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getProgress() { return progress; }
    public void setProgress(Integer progress) { this.progress = progress; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getPlannedFinishDate() { return plannedFinishDate; }
    public void setPlannedFinishDate(String plannedFinishDate) { this.plannedFinishDate = plannedFinishDate; }
}
