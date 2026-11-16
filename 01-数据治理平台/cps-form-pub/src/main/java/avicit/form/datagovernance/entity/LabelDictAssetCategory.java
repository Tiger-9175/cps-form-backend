package avicit.form.datagovernance.entity;

/**
 * 资产分类字典实体 (LABEL_DICT_ASSET_CATEGORY)
 *
 * <p>对应 GB/T 47949 数据分类标准，供 TableMetaManageView 下拉选择。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class LabelDictAssetCategory {

    private Long id;
    /** 分类编码（如 AC-01） */
    private String code;
    /** 分类名称 */
    private String name;
    /** 分类描述 */
    private String description;
    /** 排序号 */
    private Integer sortOrder;
    /** 是否启用（1是/0否） */
    private Integer enabled;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
