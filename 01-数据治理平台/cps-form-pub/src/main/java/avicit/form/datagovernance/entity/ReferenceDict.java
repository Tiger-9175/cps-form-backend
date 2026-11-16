package avicit.form.datagovernance.entity;

/**
 * 参考数据码表实体 (REFERENCE_DICT)
 *
 * <p>对应数据标准菜单「参考数据管理 - 码表目录」：码表编码、名称、所属系统、
 * 描述、启用状态、生效日期等。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
public class ReferenceDict {

    private Long id;
    private String code;
    private String name;
    private String systemCode;
    private String systemName;
    private String description;
    private String status;
    private Integer enabled;
    private String effectiveDate;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSystemCode() { return systemCode; }
    public void setSystemCode(String systemCode) { this.systemCode = systemCode; }

    public String getSystemName() { return systemName; }
    public void setSystemName(String systemName) { this.systemName = systemName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(String effectiveDate) { this.effectiveDate = effectiveDate; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
