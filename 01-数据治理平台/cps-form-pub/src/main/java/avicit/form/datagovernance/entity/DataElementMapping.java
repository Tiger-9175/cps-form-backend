package avicit.form.datagovernance.entity;

/**
 * 数据元字段映射实体 (DATA_ELEMENT_MAPPING)
 *
 * <p>对应数据标准菜单「数据元管理 - 字段映射」：将数据元（语义字段定义）
 * 映射到物理表/字段，并记录合规状态与差异说明。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
public class DataElementMapping {

    private Long id;
    private String elementCode;
    private String elementName;
    private String tableName;
    private String tablespaceName;
    private String columnName;
    private String fieldType;
    private Integer fieldLength;
    private String complianceStatus;
    private String complianceDetail;
    private String status;
    private String createTime;
    private String updateTime;

    /** 物理锚点键（表空间::表名.字段名），仅查询时组装，不落库 */
    private String anchorKey;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getElementCode() { return elementCode; }
    public void setElementCode(String elementCode) { this.elementCode = elementCode; }

    public String getElementName() { return elementName; }
    public void setElementName(String elementName) { this.elementName = elementName; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespaceName() { return tablespaceName; }
    public void setTablespaceName(String tablespaceName) { this.tablespaceName = tablespaceName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getFieldType() { return fieldType; }
    public void setFieldType(String fieldType) { this.fieldType = fieldType; }

    public Integer getFieldLength() { return fieldLength; }
    public void setFieldLength(Integer fieldLength) { this.fieldLength = fieldLength; }

    public String getComplianceStatus() { return complianceStatus; }
    public void setComplianceStatus(String complianceStatus) { this.complianceStatus = complianceStatus; }

    public String getComplianceDetail() { return complianceDetail; }
    public void setComplianceDetail(String complianceDetail) { this.complianceDetail = complianceDetail; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getAnchorKey() { return anchorKey; }
    public void setAnchorKey(String anchorKey) { this.anchorKey = anchorKey; }
}
