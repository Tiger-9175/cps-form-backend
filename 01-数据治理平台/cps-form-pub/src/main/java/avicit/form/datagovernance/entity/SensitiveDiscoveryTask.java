package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 敏感数据发现任务实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class SensitiveDiscoveryTask extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 任务名称 */
    private String taskName;
    /** 扫描范围 */
    private String scanScope;
    /** 扫描方式 */
    private String scanMethod;
    /** 状态 */
    private String status;
    /** 总表数 */
    private Integer totalTables;
    /** 已扫描表数 */
    private Integer scannedTables;
    /** 已发现列数 */
    private Integer foundColumns;
    /** 开始时间 */
    private String startTime;
    /** 结束时间 */
    private String endTime;

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getScanScope() { return scanScope; }
    public void setScanScope(String scanScope) { this.scanScope = scanScope; }

    public String getScanMethod() { return scanMethod; }
    public void setScanMethod(String scanMethod) { this.scanMethod = scanMethod; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getTotalTables() { return totalTables; }
    public void setTotalTables(Integer totalTables) { this.totalTables = totalTables; }

    public Integer getScannedTables() { return scannedTables; }
    public void setScannedTables(Integer scannedTables) { this.scannedTables = scannedTables; }

    public Integer getFoundColumns() { return foundColumns; }
    public void setFoundColumns(Integer foundColumns) { this.foundColumns = foundColumns; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
