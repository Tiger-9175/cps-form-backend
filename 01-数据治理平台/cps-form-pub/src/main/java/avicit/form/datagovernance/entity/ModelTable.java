package avicit.form.datagovernance.entity;

/**
 * 模型表设计实体 (DM_MODEL_TABLE)
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
public class ModelTable {

    private Long id;
    /** 所属模型ID */
    private Long modelId;
    /** 表名 */
    private String tableName;
    /** 表中文名 */
    private String tableAlias;
    /** 表描述 */
    private String tableDesc;
    /** 分区字段 */
    private String partitionCol;
    /** 排序序号 */
    private Integer sortOrder;
    /** 来源逻辑表ID（派生自逻辑模型时写入） */
    private Long sourceTableId;
    /** 物理建表目标表空间（空则默认 LCQD） */
    private String tablespace;

    /** 关联字段列表（非持久化） */
    private java.util.List<ModelField> fields;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getModelId() { return modelId; }
    public void setModelId(Long modelId) { this.modelId = modelId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTableAlias() { return tableAlias; }
    public void setTableAlias(String tableAlias) { this.tableAlias = tableAlias; }

    public String getTableDesc() { return tableDesc; }
    public void setTableDesc(String tableDesc) { this.tableDesc = tableDesc; }

    public String getPartitionCol() { return partitionCol; }
    public void setPartitionCol(String partitionCol) { this.partitionCol = partitionCol; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public Long getSourceTableId() { return sourceTableId; }
    public void setSourceTableId(Long sourceTableId) { this.sourceTableId = sourceTableId; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public java.util.List<ModelField> getFields() { return fields; }
    public void setFields(java.util.List<ModelField> fields) { this.fields = fields; }
}
