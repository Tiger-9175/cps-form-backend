package avicit.form.datagovernance.entity;

/**
 * 废弃表分析结果实体
 * 对应 QualityCheckMapper.findAbandonedTables 查询结果
 *
 * @author datagovernance Team
 */
public class AbandonedTableInfo {

    private String tableName;
    private String tablespace;
    private Long numRows;
    private String lastAnalyzed;
    private Long riskScore;
    private String reason1;
    private String reason2;
    private String reason3;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public Long getNumRows() { return numRows; }
    public void setNumRows(Long numRows) { this.numRows = numRows; }

    public String getLastAnalyzed() { return lastAnalyzed; }
    public void setLastAnalyzed(String lastAnalyzed) { this.lastAnalyzed = lastAnalyzed; }

    public Long getRiskScore() { return riskScore; }
    public void setRiskScore(Long riskScore) { this.riskScore = riskScore; }

    public String getReason1() { return reason1; }
    public void setReason1(String reason1) { this.reason1 = reason1; }

    public String getReason2() { return reason2; }
    public void setReason2(String reason2) { this.reason2 = reason2; }

    public String getReason3() { return reason3; }
    public void setReason3(String reason3) { this.reason3 = reason3; }
}
