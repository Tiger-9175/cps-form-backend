package avicit.form.datagovernance.entity;

import java.util.List;

/**
 * 表结构变更日志实体 (TABLE_CHANGE_LOG 查询结果)
 * 用于 SchemaMonitor 模块变更日志展示、分页、趋势统计
 *
 * <p>同时作为 DAO 查询参数载体（强类型替代 Map），
 * 包含动态 SQL 条件字段（days / pageNum / pageSize 等）。</p>
 *
 * @author datagovernance Team
 */
public class ChangeLog {

    // ========== 持久化字段 ==========
    private Long id;
    private String tableOwner;
    private String tableName;
    private String tablespace;
    private String changeType;
    private String columnName;
    private String oldValue;
    private String newValue;
    private String changeTime;
    private String isConfirmed;
    private String remark;
    private String impactInfo;
    private String tablespaceName;

    // ========== 查询参数字段（非持久化，仅用于 MyBatis 动态 SQL 传参） ==========
    private Integer days;
    private Integer pageNum;
    private Integer pageSize;
    private String weekStart;
    private String weekEnd;
    private String status;
    private String keyword;
    private Integer limit;
    private List<String> subscribedTables;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTableOwner() { return tableOwner; }
    public void setTableOwner(String tableOwner) { this.tableOwner = tableOwner; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getOldValue() { return oldValue; }
    public void setOldValue(String oldValue) { this.oldValue = oldValue; }

    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }

    public String getChangeTime() { return changeTime; }
    public void setChangeTime(String changeTime) { this.changeTime = changeTime; }

    public String getIsConfirmed() { return isConfirmed; }
    public void setIsConfirmed(String isConfirmed) { this.isConfirmed = isConfirmed; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getImpactInfo() { return impactInfo; }
    public void setImpactInfo(String impactInfo) { this.impactInfo = impactInfo; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    // ========== 查询参数 getter/setter ==========
    public Integer getDays() { return days; }
    public void setDays(Integer days) { this.days = days; }

    public Integer getPageNum() { return pageNum; }
    public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

    public String getWeekStart() { return weekStart; }
    public void setWeekStart(String weekStart) { this.weekStart = weekStart; }

    public String getWeekEnd() { return weekEnd; }
    public void setWeekEnd(String weekEnd) { this.weekEnd = weekEnd; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public Integer getLimit() { return limit; }
    public void setLimit(Integer limit) { this.limit = limit; }

    public List<String> getSubscribedTables() { return subscribedTables; }
    public void setSubscribedTables(List<String> subscribedTables) { this.subscribedTables = subscribedTables; }
}
