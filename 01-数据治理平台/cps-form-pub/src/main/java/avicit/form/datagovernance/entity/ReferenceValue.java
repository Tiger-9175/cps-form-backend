package avicit.form.datagovernance.entity;

/**
 * 参考数据码值实体 (REFERENCE_VALUE)
 *
 * <p>对应数据标准菜单「参考数据管理 - 码值管理」：码值编码、名称、英文名称、
 * 描述、启用状态、排序、生效/失效日期等。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
public class ReferenceValue {

    private Long id;
    private Long dictId;
    private String code;
    private String name;
    private String enName;
    private String description;
    private Integer status;
    private Integer sortOrder;
    private String effectiveDate;
    private String expireDate;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDictId() { return dictId; }
    public void setDictId(Long dictId) { this.dictId = dictId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEnName() { return enName; }
    public void setEnName(String enName) { this.enName = enName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(String effectiveDate) { this.effectiveDate = effectiveDate; }

    public String getExpireDate() { return expireDate; }
    public void setExpireDate(String expireDate) { this.expireDate = expireDate; }
}
