package avicit.form.datagovernance.entity;

/**
 * 模型字段设计实体 (DM_MODEL_FIELD)
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
public class ModelField {

    private Long id;
    /** 所属表ID */
    private Long tableId;
    /** 字段名 */
    private String fieldName;
    /** 字段类型（VARCHAR2/NUMBER/DATE/CLOB等） */
    private String fieldType;
    /** 字段长度 */
    private Integer fieldLength;
    /** 小数位 */
    private Integer fieldScale;
    /** 是否可空（1是/0否） */
    private Integer isNullable;
    /** 是否主键（1是/0否） */
    private Integer isPk;
    /** 默认值 */
    private String defaultValue;
    /** 字段注释 */
    private String fieldComment;
    /** 排序序号 */
    private Integer sortOrder;
    /** 字段锚点键（tableName.columnName），下游模块引用 */
    private String anchorKey;
    /** 来源逻辑字段ID（派生自逻辑模型时写入，用于字段锁定） */
    private Long sourceFieldId;

    /** 外键引用目标物理表（空表示非外键）。真实物理外键：FK_TARGET_TABLE */
    private String fkTargetTable;

    /** 外键引用目标物理表的字段（配合 fkTargetTable 生效） */
    private String fkTargetColumn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTableId() { return tableId; }
    public void setTableId(Long tableId) { this.tableId = tableId; }

    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }

    public String getFieldType() { return fieldType; }
    public void setFieldType(String fieldType) { this.fieldType = fieldType; }

    public Integer getFieldLength() { return fieldLength; }
    public void setFieldLength(Integer fieldLength) { this.fieldLength = fieldLength; }

    public Integer getFieldScale() { return fieldScale; }
    public void setFieldScale(Integer fieldScale) { this.fieldScale = fieldScale; }

    public Integer getIsNullable() { return isNullable; }
    public void setIsNullable(Integer isNullable) { this.isNullable = isNullable; }

    public Integer getIsPk() { return isPk; }
    public void setIsPk(Integer isPk) { this.isPk = isPk; }

    public String getDefaultValue() { return defaultValue; }
    public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

    public String getFieldComment() { return fieldComment; }
    public void setFieldComment(String fieldComment) { this.fieldComment = fieldComment; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getAnchorKey() { return anchorKey; }
    public void setAnchorKey(String anchorKey) { this.anchorKey = anchorKey; }

    public Long getSourceFieldId() { return sourceFieldId; }
    public void setSourceFieldId(Long sourceFieldId) { this.sourceFieldId = sourceFieldId; }

    public String getFkTargetTable() { return fkTargetTable; }
    public void setFkTargetTable(String fkTargetTable) { this.fkTargetTable = fkTargetTable; }

    public String getFkTargetColumn() { return fkTargetColumn; }
    public void setFkTargetColumn(String fkTargetColumn) { this.fkTargetColumn = fkTargetColumn; }
}
