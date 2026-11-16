package avicit.form.datagovernance.entity;

/**
 * 变更监控规则实体 (CHANGE_MONITOR_RULE)
 *
 * @author datagovernance Team
 */
public class ChangeMonitorRule {

    private Long id;
    private String ruleName;
    private String ruleDesc;
    private String monitorType;
    private String tablespace;
    private String tableName;
    private String columnPattern;
    private String notifyEmails;
    private String enabled;
    private String createTime;
    /** @deprecated DDL 无 UPDATE_TIME 列，查询时不会被填充 */
    @Deprecated
    private String updateTime;
    /** 监控范围类型（对应 SCOPE_TYPE 列） */
    private String scopeType;
    /** 监控范围配置（对应 SCOPE_CONFIG 列） */
    private String scopeConfig;
    /** 总执行次数（对应 TOTAL_RUNS 列） */
    private Long totalRuns;
    /** 最后执行时间（对应 LAST_RUN_TIME 列） */
    private String lastRunTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getRuleDesc() { return ruleDesc; }
    public void setRuleDesc(String ruleDesc) { this.ruleDesc = ruleDesc; }

    public String getMonitorType() { return monitorType; }
    public void setMonitorType(String monitorType) { this.monitorType = monitorType; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnPattern() { return columnPattern; }
    public void setColumnPattern(String columnPattern) { this.columnPattern = columnPattern; }

    public String getNotifyEmails() { return notifyEmails; }
    public void setNotifyEmails(String notifyEmails) { this.notifyEmails = notifyEmails; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    /** @deprecated DDL 无 UPDATE_TIME 列，查询时不会被填充 */
    @Deprecated
    public String getUpdateTime() { return updateTime; }
    @Deprecated
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public String getScopeConfig() { return scopeConfig; }
    public void setScopeConfig(String scopeConfig) { this.scopeConfig = scopeConfig; }

    public Long getTotalRuns() { return totalRuns; }
    public void setTotalRuns(Long totalRuns) { this.totalRuns = totalRuns; }

    public String getLastRunTime() { return lastRunTime; }
    public void setLastRunTime(String lastRunTime) { this.lastRunTime = lastRunTime; }
}
