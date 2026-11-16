package avicit.form.datagovernance.entity;

/**
 * 变更影响预测实体 (CHANGE_IMPACT_PREDICTION)
 *
 * @author datagovernance Team
 */
public class ChangeImpactPrediction {

    private Long id;
    private String targetTable;
    private String targetColumn;
    private String changeType;
    private String impactLevel;
    private Integer affectedFields;
    private Integer affectedTables;
    private Integer maxDepth;
    private String impactDetail;
    private String suggestion;
    private String operator;
    private String predictTime;
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTargetTable() { return targetTable; }
    public void setTargetTable(String targetTable) { this.targetTable = targetTable; }

    public String getTargetColumn() { return targetColumn; }
    public void setTargetColumn(String targetColumn) { this.targetColumn = targetColumn; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }

    public String getImpactLevel() { return impactLevel; }
    public void setImpactLevel(String impactLevel) { this.impactLevel = impactLevel; }

    public Integer getAffectedFields() { return affectedFields; }
    public void setAffectedFields(Integer affectedFields) { this.affectedFields = affectedFields; }

    public Integer getAffectedTables() { return affectedTables; }
    public void setAffectedTables(Integer affectedTables) { this.affectedTables = affectedTables; }

    public Integer getMaxDepth() { return maxDepth; }
    public void setMaxDepth(Integer maxDepth) { this.maxDepth = maxDepth; }

    public String getImpactDetail() { return impactDetail; }
    public void setImpactDetail(String impactDetail) { this.impactDetail = impactDetail; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getPredictTime() { return predictTime; }
    public void setPredictTime(String predictTime) { this.predictTime = predictTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
