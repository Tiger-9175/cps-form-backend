package avicit.form.datagovernance.entity;

/**
 * 数据元实体 (DATA_ELEMENT)
 *
 * <p>对应数据标准菜单「数据元管理」的字段结构定义：标识符、中文/英文名称、
 * 定义、数据类型/格式、值域、计量单位、来源标准、敏感等级、关联术语等。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
public class DataElement {

    private Long id;
    private String elementCode;
    private String chName;
    private String enName;
    private String definition;
    private String dataType;
    private String dataFormat;
    private String valueDomain;
    private String unit;
    private String standardSource;
    private String sensitiveLevel;
    private String termCode;
    private String termName;
    private String status;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getElementCode() { return elementCode; }
    public void setElementCode(String elementCode) { this.elementCode = elementCode; }

    public String getChName() { return chName; }
    public void setChName(String chName) { this.chName = chName; }

    public String getEnName() { return enName; }
    public void setEnName(String enName) { this.enName = enName; }

    public String getDefinition() { return definition; }
    public void setDefinition(String definition) { this.definition = definition; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getDataFormat() { return dataFormat; }
    public void setDataFormat(String dataFormat) { this.dataFormat = dataFormat; }

    public String getValueDomain() { return valueDomain; }
    public void setValueDomain(String valueDomain) { this.valueDomain = valueDomain; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getStandardSource() { return standardSource; }
    public void setStandardSource(String standardSource) { this.standardSource = standardSource; }

    public String getSensitiveLevel() { return sensitiveLevel; }
    public void setSensitiveLevel(String sensitiveLevel) { this.sensitiveLevel = sensitiveLevel; }

    public String getTermCode() { return termCode; }
    public void setTermCode(String termCode) { this.termCode = termCode; }

    public String getTermName() { return termName; }
    public void setTermName(String termName) { this.termName = termName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
