package avicit.form.datagovernance.entity;

/**
 * Oracle 表列信息实体 (ALL_TAB_COLUMNS + ALL_COL_COMMENTS 查询结果)
 *
 * @author datagovernance Team
 */
public class OracleColumnInfo {

    private String columnName;
    private String dataType;
    private Integer dataLength;
    private Integer dataPrecision;
    private Integer dataScale;
    private String nullable;
    private String comments;

    /** 以下为合并 ColumnBusinessMeta 的扩展字段，用于 DataPreviewService 合并结果 */
    private String businessName;
    private String businessDesc;
    private String sensitiveLevel;
    private String dataDomain;

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public Integer getDataLength() { return dataLength; }
    public void setDataLength(Integer dataLength) { this.dataLength = dataLength; }

    public Integer getDataPrecision() { return dataPrecision; }
    public void setDataPrecision(Integer dataPrecision) { this.dataPrecision = dataPrecision; }

    public Integer getDataScale() { return dataScale; }
    public void setDataScale(Integer dataScale) { this.dataScale = dataScale; }

    public String getNullable() { return nullable; }
    public void setNullable(String nullable) { this.nullable = nullable; }

    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessDesc() { return businessDesc; }
    public void setBusinessDesc(String businessDesc) { this.businessDesc = businessDesc; }

    public String getSensitiveLevel() { return sensitiveLevel; }
    public void setSensitiveLevel(String sensitiveLevel) { this.sensitiveLevel = sensitiveLevel; }

    public String getDataDomain() { return dataDomain; }
    public void setDataDomain(String dataDomain) { this.dataDomain = dataDomain; }
}
