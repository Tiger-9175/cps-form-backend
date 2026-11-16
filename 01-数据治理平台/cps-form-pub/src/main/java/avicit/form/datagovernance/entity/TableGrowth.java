package avicit.form.datagovernance.entity;

/**
 * 表数据增长实体 (TABLE_GROWTH 查询结果)
 *
 * @author datagovernance Team
 */
public class TableGrowth {

    private String tableName;
    private String tablespace;
    private Double growthRate;
    private Long numRows;
    private String snapshotDate;
    private Long previousRows;
    private String previousDate;
    /** 当前行数（findHighGrowth 查询用别名，对应 NUM_ROWS 列） */
    private Long currentRows;
    /** 快照时间（findLatestSnapshot 查询用别名，对应 SNAPSHOT_TIME 列） */
    private String snapshotTime;
    /** 表数量（findLatestSnapshot 查询用别名，统计 TABLE_NAME 去重数） */
    private Long tableCount;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public Double getGrowthRate() { return growthRate; }
    public void setGrowthRate(Double growthRate) { this.growthRate = growthRate; }

    public Long getNumRows() { return numRows; }
    public void setNumRows(Long numRows) { this.numRows = numRows; }

    public String getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(String snapshotDate) { this.snapshotDate = snapshotDate; }

    public Long getPreviousRows() { return previousRows; }
    public void setPreviousRows(Long previousRows) { this.previousRows = previousRows; }

    public String getPreviousDate() { return previousDate; }
    public void setPreviousDate(String previousDate) { this.previousDate = previousDate; }

    public Long getCurrentRows() { return currentRows; }
    public void setCurrentRows(Long currentRows) { this.currentRows = currentRows; }

    public String getSnapshotTime() { return snapshotTime; }
    public void setSnapshotTime(String snapshotTime) { this.snapshotTime = snapshotTime; }

    public Long getTableCount() { return tableCount; }
    public void setTableCount(Long tableCount) { this.tableCount = tableCount; }
}
