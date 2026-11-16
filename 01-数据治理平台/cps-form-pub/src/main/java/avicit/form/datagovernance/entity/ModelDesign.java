package avicit.form.datagovernance.entity;

/**
 * 数据模型设计实体 (DM_MODEL)
 *
 * <p>模型主表，记录模型的基本信息和当前状态。
 * 一个模型可包含多张表，每张表包含多个字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
public class ModelDesign {

    private Long id;
    /** 模型名称（唯一） */
    private String modelName;
    /** 模型描述 */
    private String modelDesc;
    /** 目标分层（ODS/DWD/DWS/DIM/ADS） */
    private String layerCode;
    /** 所属业务域ID */
    private Long businessDomainId;
    /** 所属业务域名称 */
    private String businessDomainName;
    /** 源概念模型ID（派生来源） */
    private Long conceptModelId;
    /** 源逻辑模型ID（派生来源） */
    private Long logicalModelId;
    /** 源逻辑模型名称（冗余/联表查询字段） */
    private String logicalModelName;
    /** 模型类型：PHYSICAL（物理模型） */
    private String modelType;
    /** 源表列表（JSON数组） */
    private String sourceTables;
    /** 状态：DRAFT/PUBLISHED */
    private String status;
    /** 创建人 */
    private String createdBy;
    /** 当前版本号 */
    private Integer currentVersion;
    private String createTime;
    private String updateTime;

    // === 关联数据（非持久化字段） ===
    /** 模型下的表列表 */
    private java.util.List<ModelTable> tables;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public String getModelDesc() { return modelDesc; }
    public void setModelDesc(String modelDesc) { this.modelDesc = modelDesc; }

    public String getLayerCode() { return layerCode; }
    public void setLayerCode(String layerCode) { this.layerCode = layerCode; }

    public Long getBusinessDomainId() { return businessDomainId; }
    public void setBusinessDomainId(Long businessDomainId) { this.businessDomainId = businessDomainId; }

    public String getBusinessDomainName() { return businessDomainName; }
    public void setBusinessDomainName(String businessDomainName) { this.businessDomainName = businessDomainName; }

    public Long getConceptModelId() { return conceptModelId; }
    public void setConceptModelId(Long conceptModelId) { this.conceptModelId = conceptModelId; }

    public Long getLogicalModelId() { return logicalModelId; }
    public void setLogicalModelId(Long logicalModelId) { this.logicalModelId = logicalModelId; }

    public String getLogicalModelName() { return logicalModelName; }
    public void setLogicalModelName(String logicalModelName) { this.logicalModelName = logicalModelName; }

    public String getModelType() { return modelType; }
    public void setModelType(String modelType) { this.modelType = modelType; }

    public String getSourceTables() { return sourceTables; }
    public void setSourceTables(String sourceTables) { this.sourceTables = sourceTables; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public Integer getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(Integer currentVersion) { this.currentVersion = currentVersion; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public java.util.List<ModelTable> getTables() { return tables; }
    public void setTables(java.util.List<ModelTable> tables) { this.tables = tables; }
}
