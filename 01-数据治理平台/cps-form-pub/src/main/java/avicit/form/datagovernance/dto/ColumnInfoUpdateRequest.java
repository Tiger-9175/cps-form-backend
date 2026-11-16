package avicit.form.datagovernance.dto;

/**
 * 字段信息 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ColumnInfoUpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 表ID */
    private Long tableId;

    /** 表名 */
    private String tableName;

    /** 字段名 */
    private String columnName;

    /** 数据类型 */
    private String dataType;

    /** 允许空:Y/N */
    private String nullable;

    /** 主键:Y/N */
    private String isPk;

    /** 注释 */
    private String comment;

    /** 字段顺序 */
    private Integer ordinalPosition;

    /** 长度 */
    private Integer dataLength;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTableId() { return tableId; }
    public void setTableId(Long tableId) { this.tableId = tableId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getNullable() { return nullable; }
    public void setNullable(String nullable) { this.nullable = nullable; }

    public String getIsPk() { return isPk; }
    public void setIsPk(String isPk) { this.isPk = isPk; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Integer getOrdinalPosition() { return ordinalPosition; }
    public void setOrdinalPosition(Integer ordinalPosition) { this.ordinalPosition = ordinalPosition; }

    public Integer getDataLength() { return dataLength; }
    public void setDataLength(Integer dataLength) { this.dataLength = dataLength; }

}