package avicit.form.datagovernance.entity;

/**
 * 参考数据码值映射实体 (REFERENCE_MAPPING)
 *
 * <p>对应数据标准菜单「参考数据管理 - 码值映射」：记录源系统码值与
 * 目标系统码值的对应关系。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
public class ReferenceMapping {

    private Long id;
    private String sourceSystem;
    private String sourceSystemName;
    private String sourceCode;
    private String sourceName;
    private String targetSystem;
    private String targetSystemName;
    private String targetCode;
    private String targetName;
    private String status;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSourceSystem() { return sourceSystem; }
    public void setSourceSystem(String sourceSystem) { this.sourceSystem = sourceSystem; }

    public String getSourceSystemName() { return sourceSystemName; }
    public void setSourceSystemName(String sourceSystemName) { this.sourceSystemName = sourceSystemName; }

    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public String getTargetSystem() { return targetSystem; }
    public void setTargetSystem(String targetSystem) { this.targetSystem = targetSystem; }

    public String getTargetSystemName() { return targetSystemName; }
    public void setTargetSystemName(String targetSystemName) { this.targetSystemName = targetSystemName; }

    public String getTargetCode() { return targetCode; }
    public void setTargetCode(String targetCode) { this.targetCode = targetCode; }

    public String getTargetName() { return targetName; }
    public void setTargetName(String targetName) { this.targetName = targetName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
