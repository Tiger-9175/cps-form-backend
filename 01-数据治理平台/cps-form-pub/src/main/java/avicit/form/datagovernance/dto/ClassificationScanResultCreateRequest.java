package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 分类扫描结果 - 新增请求 DTO
 *
 * <p>不含 id/createTime/updateTime 等审计字段（由系统自动填充）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ClassificationScanResultCreateRequest {

    /** 任务ID */
    private Long taskId;

    /** 表名 */
    @NotNull
    private String tableName;

    /** 字段名 */
    @NotNull
    private String columnName;

    /** 匹配规则 */
    private String matchedRule;

    /** 匹配分级 */
    private String matchedGrade;

    /** 分级名称 */
    @NotNull
    private String gradeName;

    /** 确认状态:PENDING/CONFIRMED/IGNORED */
    private String confirmStatus;

    /** 扫描时间 */
    private String scanTime;

    /** 确认人 */
    private String confirmer;

    /** 忽略原因 */
    private String ignoreReason;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getMatchedRule() { return matchedRule; }
    public void setMatchedRule(String matchedRule) { this.matchedRule = matchedRule; }

    public String getMatchedGrade() { return matchedGrade; }
    public void setMatchedGrade(String matchedGrade) { this.matchedGrade = matchedGrade; }

    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) { this.gradeName = gradeName; }

    public String getConfirmStatus() { return confirmStatus; }
    public void setConfirmStatus(String confirmStatus) { this.confirmStatus = confirmStatus; }

    public String getScanTime() { return scanTime; }
    public void setScanTime(String scanTime) { this.scanTime = scanTime; }

    public String getConfirmer() { return confirmer; }
    public void setConfirmer(String confirmer) { this.confirmer = confirmer; }

    public String getIgnoreReason() { return ignoreReason; }
    public void setIgnoreReason(String ignoreReason) { this.ignoreReason = ignoreReason; }

}