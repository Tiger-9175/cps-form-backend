package avicit.form.datagovernance.entity;

/**
 * 表关系配置实体 (TABLE_RELATION_CONFIG)
 *
 * @author datagovernance Team
 */
public class RelationConfig {

    private Long id;
    private String childTable;
    private String childColumn;
    private String childTablespace;
    private String parentTable;
    private String parentColumn;
    private String parentTablespace;
    private String keyName;
    private Double confidence;
    private String source;
    private String status;
    private String relationType;
    private String description;
    private String discoverTime;

    // ====== 查询参数（非数据库字段，仅用于 MyBatis 参数传递） ======
    private String keyword;
    private Integer offset;
    private Integer pageSize;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getChildTable() { return childTable; }
    public void setChildTable(String childTable) { this.childTable = childTable; }

    public String getChildColumn() { return childColumn; }
    public void setChildColumn(String childColumn) { this.childColumn = childColumn; }

    public String getChildTablespace() { return childTablespace; }
    public void setChildTablespace(String childTablespace) { this.childTablespace = childTablespace; }

    public String getParentTable() { return parentTable; }
    public void setParentTable(String parentTable) { this.parentTable = parentTable; }

    public String getParentColumn() { return parentColumn; }
    public void setParentColumn(String parentColumn) { this.parentColumn = parentColumn; }

    public String getParentTablespace() { return parentTablespace; }
    public void setParentTablespace(String parentTablespace) { this.parentTablespace = parentTablespace; }

    public String getKeyName() { return keyName; }
    public void setKeyName(String keyName) { this.keyName = keyName; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDiscoverTime() { return discoverTime; }
    public void setDiscoverTime(String discoverTime) { this.discoverTime = discoverTime; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public Integer getOffset() { return offset; }
    public void setOffset(Integer offset) { this.offset = offset; }

    public Integer getPageSize() { return pageSize; }
    public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }
}
