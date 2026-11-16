package avicit.form.datagovernance.entity;

/**
 * Oracle 表基本信息实体 (ALL_TABLES 查询结果)
 *
 * @author datagovernance Team
 */
public class OracleTableInfo {

    private String tableName;
    private String tablespace;
    private String lastAnalyzed;
    private Long numRows;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getLastAnalyzed() { return lastAnalyzed; }
    public void setLastAnalyzed(String lastAnalyzed) { this.lastAnalyzed = lastAnalyzed; }

    public Long getNumRows() { return numRows; }
    public void setNumRows(Long numRows) { this.numRows = numRows; }
}
