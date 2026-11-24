package avicit.form.chatbi.next.semantic;

public class SemanticRelation {

    /** 稳定标识；旧 JSON 没有 id 时由注册表加载时补生成。 */
    private String id;
    private String leftDataset;
    private String leftColumn;
    private String rightDataset;
    private String rightColumn;
    private String joinType = "LEFT JOIN";
    private String cardinality = "MANY_TO_ONE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLeftDataset() { return leftDataset; }
    public void setLeftDataset(String leftDataset) { this.leftDataset = leftDataset; }

    public String getLeftColumn() { return leftColumn; }
    public void setLeftColumn(String leftColumn) { this.leftColumn = leftColumn; }

    public String getRightDataset() { return rightDataset; }
    public void setRightDataset(String rightDataset) { this.rightDataset = rightDataset; }

    public String getRightColumn() { return rightColumn; }
    public void setRightColumn(String rightColumn) { this.rightColumn = rightColumn; }

    public String getJoinType() { return joinType; }
    public void setJoinType(String joinType) { this.joinType = joinType; }

    public String getCardinality() { return cardinality; }
    public void setCardinality(String cardinality) { this.cardinality = cardinality; }
}
