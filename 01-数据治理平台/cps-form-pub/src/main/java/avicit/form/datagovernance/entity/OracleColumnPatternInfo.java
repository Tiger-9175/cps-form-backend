package avicit.form.datagovernance.entity;

/**
 * Oracle 列模式匹配信息实体 (getAllColumnsLikePattern 查询结果)
 *
 * @author datagovernance Team
 */
public class OracleColumnPatternInfo {

    private String columnName;
    private String tableName;

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }
}
