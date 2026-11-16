package avicit.form.datagovernance.dto;

/**
 * 标准条目 - 响应 DTO
 *
 * <p>包含所有字段（含 id/createTime/updateTime/createBy/updateBy）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataStandardItemResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 条目名 */
    private String itemName;

    /** 目录ID */
    private Long catalogId;

    /** 标准类型:代码类/指标类/业务类/技术类 */
    private String standardType;

    /** 数据类型:STRING/NUMBER/ENUM */
    private String dataType;

    /** 描述 */
    private String description;

    /** 状态:PUBLISHED/DRAFT */
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public Long getCatalogId() { return catalogId; }
    public void setCatalogId(Long catalogId) { this.catalogId = catalogId; }

    public String getStandardType() { return standardType; }
    public void setStandardType(String standardType) { this.standardType = standardType; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

}