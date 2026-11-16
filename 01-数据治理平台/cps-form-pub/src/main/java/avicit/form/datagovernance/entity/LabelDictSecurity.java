package avicit.form.datagovernance.entity;

/**
 * 安全分级字典实体 (LABEL_DICT_SECURITY)
 *
 * <p>对应 GB/T 43697 数据分类分级规则，含安全分类（CATEGORY）和安全级别（LEVEL）。
 * LEVEL 通过 PARENT_CODE 关联到 CATEGORY。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class LabelDictSecurity {

    private Long id;
    /** 编码（分类或级别编码） */
    private String code;
    /** 名称 */
    private String name;
    /** 类型：CATEGORY(分类) / LEVEL(级别) */
    private String levelType;
    /** 父编码（LEVEL 关联到 CATEGORY，CATEGORY 为 NULL） */
    private String parentCode;
    /** 描述 */
    private String description;
    /** 排序号 */
    private Integer sortOrder;
    /** 是否启用 */
    private Integer enabled;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLevelType() { return levelType; }
    public void setLevelType(String levelType) { this.levelType = levelType; }

    public String getParentCode() { return parentCode; }
    public void setParentCode(String parentCode) { this.parentCode = parentCode; }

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
