package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据剖析任务实体
 *
 * @author datagovernance Team
 */
public class ProfilingTask extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表名 */
    private String tableName;
    /** 表中文名 */
    private String tableCnName;
    /** 状态 */
    private String status;
    /** 总列数 */
    private Integer totalColumns;
    /** 已完成列数 */
    private Integer completedColumns;
    /** 总行数 */
    private Long totalRows;
    /** 开始时间 */
    private String startTime;
    /** 结束时间 */
    private String endTime;
    /** 错误信息 */
    private String errorMsg;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTableCnName() { return tableCnName; }
    public void setTableCnName(String tableCnName) { this.tableCnName = tableCnName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getTotalColumns() { return totalColumns; }
    public void setTotalColumns(Integer totalColumns) { this.totalColumns = totalColumns; }

    public Integer getCompletedColumns() { return completedColumns; }
    public void setCompletedColumns(Integer completedColumns) { this.completedColumns = completedColumns; }

    public Long getTotalRows() { return totalRows; }
    public void setTotalRows(Long totalRows) { this.totalRows = totalRows; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
}
