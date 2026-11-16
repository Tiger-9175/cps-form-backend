package avicit.form.datagovernance.entity;

/**
 * 外键约束信息实体
 * 对应 QualityCheckMapper.getFKConstraints / getFKConstraintsByTable 查询结果
 *
 * @author datagovernance Team
 */
public class FKConstraintInfo {

    private String constraintName;
    private String childTable;
    private String childColumn;
    private String parentConstraintName;
    private String parentTable;
    private String parentColumn;
    private String tablespace;

    public String getConstraintName() { return constraintName; }
    public void setConstraintName(String constraintName) { this.constraintName = constraintName; }

    public String getChildTable() { return childTable; }
    public void setChildTable(String childTable) { this.childTable = childTable; }

    public String getChildColumn() { return childColumn; }
    public void setChildColumn(String childColumn) { this.childColumn = childColumn; }

    public String getParentConstraintName() { return parentConstraintName; }
    public void setParentConstraintName(String parentConstraintName) { this.parentConstraintName = parentConstraintName; }

    public String getParentTable() { return parentTable; }
    public void setParentTable(String parentTable) { this.parentTable = parentTable; }

    public String getParentColumn() { return parentColumn; }
    public void setParentColumn(String parentColumn) { this.parentColumn = parentColumn; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }
}
