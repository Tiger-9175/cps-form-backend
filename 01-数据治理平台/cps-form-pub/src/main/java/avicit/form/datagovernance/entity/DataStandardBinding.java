package avicit.form.datagovernance.entity;

/**
 * 数据标准绑定实体 (DATA_STANDARD_BINDING)
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
public class DataStandardBinding {

    private Long id;
    private Long itemId;
    private String tableName;
    private String columnName;
    /** 表空间名（TABLESPACE_NAME），用于拼接物理唯一锚点键 tablespace::tableName.columnName */
    private String tablespaceName;
    private Integer isCompliant;
    private String checkTime;
    private String checkResult;
    private String bindReason;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public Integer getIsCompliant() { return isCompliant; }
    public void setIsCompliant(Integer isCompliant) { this.isCompliant = isCompliant; }

    public String getCheckTime() { return checkTime; }
    public void setCheckTime(String checkTime) { this.checkTime = checkTime; }

    public String getCheckResult() { return checkResult; }
    public void setCheckResult(String checkResult) { this.checkResult = checkResult; }

    public String getBindReason() { return bindReason; }
    public void setBindReason(String bindReason) { this.bindReason = bindReason; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
