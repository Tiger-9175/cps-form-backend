package avicit.form.datagovernance.entity;

import java.util.List;

/**
 * 资产分类目录树实体 (ASSET_CATEGORY)
 *
 * <p>GB/T 47949 三级分类目录：结构化/半结构化/非结构化 → 类 → 子类。
 * 供资产目录模块打标使用，打标后通过标签回写通道写入 TABLE_BUSINESS_META。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class AssetCategory {

    private Long id;
    /** 分类编码（如 STRUCT/STRUCT_CUSTOMER/STRUCT_CUSTOMER_BASIC） */
    private String code;
    /** 分类名称 */
    private String name;
    /** 父节点ID（根节点为NULL） */
    private Long parentId;
    /** 层级：1=根, 2=类, 3=子类 */
    private Integer levelNum;
    /** 适用类型：TABLE/COLUMN/BOTH */
    private String categoryType;
    /** 分类描述 */
    private String description;
    /** 排序号 */
    private Integer sortOrder;
    /** 是否启用（1是/0否） */
    private Integer enabled;
    private String createTime;
    private String updateTime;
    /** 子节点列表（非DB字段，用于构建树） */
    private List<AssetCategory> children;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public Integer getLevelNum() { return levelNum; }
    public void setLevelNum(Integer levelNum) { this.levelNum = levelNum; }

    public String getCategoryType() { return categoryType; }
    public void setCategoryType(String categoryType) { this.categoryType = categoryType; }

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

    public List<AssetCategory> getChildren() { return children; }
    public void setChildren(List<AssetCategory> children) { this.children = children; }
}
