package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.util.List;

/**
 * 逻辑模型实体 (DM_LOGICAL_MODEL)
 *
 * <p>三层建模体系第二层 — 逻辑模型主表。
 * 面向数据架构师，使用抽象数据类型设计表结构与关系，
 * 不绑定具体数据库（Oracle/MySQL 等）。</p>
 *
 * <p>逻辑模型由概念模型（{@link ConceptModel}）自动派生或手动创建，
 * 可自动派生为物理模型（{@link ModelDesign}）。</p>
 *
 * <p>标签体系在逻辑模型层挂载，包括资产分类、业务标签、
 * 数仓分层规划、数据负责人等设计态标签。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class LogicalModel extends BaseEntity {

    /** 逻辑模型名称（唯一） */
    private String modelName;

    /** 源概念模型ID（派生来源，可为 null 表示手动创建） */
    private Long conceptModelId;

    /** 源概念模型名称（冗余字段） */
    private String conceptModelName;

    /** 数仓分层：ODS / DWD / DWS / DIM / ADS */
    private String layerCode;

    /** 所属业务域ID */
    private Long businessDomainId;

    /** 所属业务域名称（冗余字段） */
    private String businessDomainName;

    /** 资产分类编码（关联资产分类字典） */
    private String assetCategoryCode;

    /** 资产分类名称（冗余字段） */
    private String assetCategoryName;

    /** 数据负责人 */
    private String ownerUser;

    /** 模型描述 */
    private String description;

    /** 状态：DRAFT / REVIEWED / PUBLISHED */
    private String status;

    /** 规范化级别：1NF / 2NF / 3NF / DENORM */
    private String normalizationLevel;

    // === 关联数据（非持久化字段） ===

    /** 逻辑表列表 */
    private List<LogicalTable> tables;

    /** 逻辑关系列表 */
    private List<LogicalRelation> relations;

    /** 派生的物理模型列表 */
    private List<ModelDesign> physicalModels;

    // ==================== Getter / Setter ====================

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public Long getConceptModelId() {
        return conceptModelId;
    }

    public void setConceptModelId(Long conceptModelId) {
        this.conceptModelId = conceptModelId;
    }

    public String getConceptModelName() {
        return conceptModelName;
    }

    public void setConceptModelName(String conceptModelName) {
        this.conceptModelName = conceptModelName;
    }

    public String getLayerCode() {
        return layerCode;
    }

    public void setLayerCode(String layerCode) {
        this.layerCode = layerCode;
    }

    public Long getBusinessDomainId() {
        return businessDomainId;
    }

    public void setBusinessDomainId(Long businessDomainId) {
        this.businessDomainId = businessDomainId;
    }

    public String getBusinessDomainName() {
        return businessDomainName;
    }

    public void setBusinessDomainName(String businessDomainName) {
        this.businessDomainName = businessDomainName;
    }

    public String getAssetCategoryCode() {
        return assetCategoryCode;
    }

    public void setAssetCategoryCode(String assetCategoryCode) {
        this.assetCategoryCode = assetCategoryCode;
    }

    public String getAssetCategoryName() {
        return assetCategoryName;
    }

    public void setAssetCategoryName(String assetCategoryName) {
        this.assetCategoryName = assetCategoryName;
    }

    public String getOwnerUser() {
        return ownerUser;
    }

    public void setOwnerUser(String ownerUser) {
        this.ownerUser = ownerUser;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNormalizationLevel() {
        return normalizationLevel;
    }

    public void setNormalizationLevel(String normalizationLevel) {
        this.normalizationLevel = normalizationLevel;
    }

    public List<LogicalTable> getTables() {
        return tables;
    }

    public void setTables(List<LogicalTable> tables) {
        this.tables = tables;
    }

    public List<LogicalRelation> getRelations() {
        return relations;
    }

    public void setRelations(List<LogicalRelation> relations) {
        this.relations = relations;
    }

    public List<ModelDesign> getPhysicalModels() {
        return physicalModels;
    }

    public void setPhysicalModels(List<ModelDesign> physicalModels) {
        this.physicalModels = physicalModels;
    }
}
