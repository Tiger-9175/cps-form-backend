package avicit.form.datagovernance.entity;

/**
 * 全量表+字段信息实体（一次查询替代 N+1 循环）
 * 对应 QualityCheckMapper.getAllColumnsWithTableInfo 查询结果
 *
 * @author datagovernance Team
 */
public class AllColumnsInfo {

    private String tableName;
    private String tablespace;
    /**
     * 表所属 schema（Oracle OWNER）。
     * <p><b>与 tablespace 的区别（重要）</b>：{@code tablespace} 是 Oracle 的<b>存储表空间名</b>
     * （如 CPS5_ALL / DW_DWD），{@code owner} 才是<b>库名/schema</b>（如 CPS5ALL / LCQD）。
     * 两者在多数表上恰好同名，但存储于非默认表空间的表（如 DW_DWD 表空间 + LCQD schema）并不同名。
     * 凡拼「schema.表名」的 SQL 必须用 owner，用 tablespace 会报 ORA-00942。</p>
     */
    private String owner;
    private String columnName;
    private String dataType;
    private Long dataLength;
    private String nullable;
    private String comments;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public Long getDataLength() { return dataLength; }
    public void setDataLength(Long dataLength) { this.dataLength = dataLength; }

    public String getNullable() { return nullable; }
    public void setNullable(String nullable) { this.nullable = nullable; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
}
