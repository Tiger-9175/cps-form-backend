package avicit.form.datagovernance.entity;

/**
 * 列级血缘实体 (COLUMN_LINEAGE)
 *
 * @author datagovernance Team
 */
public class ColumnLineage {

    private String childTable;
    private String childColumn;
    private String parentTable;
    private String parentColumn;
    private String childTablespace;
    private String parentTablespace;
    private String relationType;
    private Double confidence;

    public String getChildTable() { return childTable; }
    public void setChildTable(String childTable) { this.childTable = childTable; }

    public String getChildColumn() { return childColumn; }
    public void setChildColumn(String childColumn) { this.childColumn = childColumn; }

    public String getParentTable() { return parentTable; }
    public void setParentTable(String parentTable) { this.parentTable = parentTable; }

    public String getParentColumn() { return parentColumn; }
    public void setParentColumn(String parentColumn) { this.parentColumn = parentColumn; }

    public String getChildTablespace() { return childTablespace; }
    public void setChildTablespace(String childTablespace) { this.childTablespace = childTablespace; }

    public String getParentTablespace() { return parentTablespace; }
    public void setParentTablespace(String parentTablespace) { this.parentTablespace = parentTablespace; }

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }
}
