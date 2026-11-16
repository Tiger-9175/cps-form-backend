package avicit.form.datagovernance.entity;

/**
 * 质量检查任务实体 (QUALITY_CHECK_TASK)
 *
 * @author datagovernance Team
 */
public class QualityCheckTask {

    private Long id;
    private String taskName;
    private String checkMode;
    private String scopeType;
    private String scopeConfig;
    private String ruleConfig;
    private String status;
    private Long totalRules;
    private Long completedRules;
    private Long totalTables;
    private Long checkedTables;
    private Long issuesFound;
    private String errorMsg;
    private String operator;
    private String startTime;
    private String endTime;
    private String createTime;
    /** 范围来源：MONITOR_CONFIG(监控条目驱动) / MANUAL(手工) / ALL(全库)，P1-5 新增 */
    private String scopeSource;
    /** 任务模板 ID（模板/实例分离，P1-6 预留） */
    private Long templateId;
    /** 超时阈值（分钟），用于僵尸任务自动回收，P1-6 新增 */
    private Integer timeoutMinutes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getScopeSource() { return scopeSource; }
    public void setScopeSource(String scopeSource) { this.scopeSource = scopeSource; }

    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }

    public Integer getTimeoutMinutes() { return timeoutMinutes; }
    public void setTimeoutMinutes(Integer timeoutMinutes) { this.timeoutMinutes = timeoutMinutes; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getCheckMode() { return checkMode; }
    public void setCheckMode(String checkMode) { this.checkMode = checkMode; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public String getScopeConfig() { return scopeConfig; }
    public void setScopeConfig(String scopeConfig) { this.scopeConfig = scopeConfig; }

    public String getRuleConfig() { return ruleConfig; }
    public void setRuleConfig(String ruleConfig) { this.ruleConfig = ruleConfig; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getTotalRules() { return totalRules; }
    public void setTotalRules(Long totalRules) { this.totalRules = totalRules; }

    public Long getCompletedRules() { return completedRules; }
    public void setCompletedRules(Long completedRules) { this.completedRules = completedRules; }

    public Long getTotalTables() { return totalTables; }
    public void setTotalTables(Long totalTables) { this.totalTables = totalTables; }

    public Long getCheckedTables() { return checkedTables; }
    public void setCheckedTables(Long checkedTables) { this.checkedTables = checkedTables; }

    public Long getIssuesFound() { return issuesFound; }
    public void setIssuesFound(Long issuesFound) { this.issuesFound = issuesFound; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
