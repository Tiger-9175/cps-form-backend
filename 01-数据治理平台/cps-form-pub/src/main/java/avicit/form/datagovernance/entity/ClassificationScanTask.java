package avicit.form.datagovernance.entity;

/**
 * 扫描任务实体 (CLASSIFICATION_SCAN_TASK)
 * 记录每次分类分级扫描任务的执行状态与进度
 *
 * @author datagovernance Team
 */
public class ClassificationScanTask {

    private Long id;
    private String taskName;
    private String status;
    private String scanScope;
    private String tablespaceName;
    private String tableFilter;
    private Integer totalTables;
    private Integer scannedTables;
    private Integer matchedColumns;
    private String startTime;
    private String endTime;
    private String errorMsg;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getScanScope() { return scanScope; }
    public void setScanScope(String scanScope) { this.scanScope = scanScope; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getTableFilter() { return tableFilter; }
    public void setTableFilter(String tableFilter) { this.tableFilter = tableFilter; }

    public Integer getTotalTables() { return totalTables; }
    public void setTotalTables(Integer totalTables) { this.totalTables = totalTables; }

    public Integer getScannedTables() { return scannedTables; }
    public void setScannedTables(Integer scannedTables) { this.scannedTables = scannedTables; }

    public Integer getMatchedColumns() { return matchedColumns; }
    public void setMatchedColumns(Integer matchedColumns) { this.matchedColumns = matchedColumns; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
