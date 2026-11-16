package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.util.List;

/**
 * 概念模型实体 (DM_CONCEPT_MODEL)
 *
 * <p>三层建模体系第一层 — 概念模型主表。
 * 识别业务实体与关系，不绑定任何数据库，面向业务人员。</p>
 *
 * <p>一个概念模型包含多个概念实体（{@link ConceptEntity}），
 * 实体之间通过 {@link ConceptRelation} 建立关系。</p>
 *
 * <p>概念模型可自动派生为逻辑模型（{@link LogicalModel}），
 * 再由逻辑模型派生为物理模型（{@link ModelDesign}）。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class ConceptModel extends BaseEntity {

    /** 概念模型名称（唯一） */
    private String modelName;

    /** 主题域（如：飞行域、客舱域、财务域） */
    private String subjectArea;

    /** 所属业务域ID（关联 DM_BUSINESS_DOMAIN） */
    private Long businessDomainId;

    /** 所属业务域名称（冗余字段，减少联表查询） */
    private String businessDomainName;

    /** 模型描述 */
    private String description;

    /** 状态：DRAFT / REVIEWED / PUBLISHED */
    private String status;

    // === 关联数据（非持久化字段） ===

    /** 模型下的概念实体列表 */
    private List<ConceptEntity> entities;

    /** 模型下的实体关系列表 */
    private List<ConceptRelation> relations;

    /** 派生的逻辑模型列表 */
    private List<LogicalModel> logicalModels;

    /** 实体数量（列表展示用，非持久化字段） */
    private Integer entityCount;

    /** 关系数量（列表展示用，非持久化字段） */
    private Integer relationCount;

    // ==================== Getter / Setter ====================

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getSubjectArea() {
        return subjectArea;
    }

    public void setSubjectArea(String subjectArea) {
        this.subjectArea = subjectArea;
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

    public List<ConceptEntity> getEntities() {
        return entities;
    }

    public void setEntities(List<ConceptEntity> entities) {
        this.entities = entities;
    }

    public List<ConceptRelation> getRelations() {
        return relations;
    }

    public void setRelations(List<ConceptRelation> relations) {
        this.relations = relations;
    }

    public List<LogicalModel> getLogicalModels() {
        return logicalModels;
    }

    public void setLogicalModels(List<LogicalModel> logicalModels) {
        this.logicalModels = logicalModels;
    }

    public Integer getEntityCount() {
        return entityCount;
    }

    public void setEntityCount(Integer entityCount) {
        this.entityCount = entityCount;
    }

    public Integer getRelationCount() {
        return relationCount;
    }

    public void setRelationCount(Integer relationCount) {
        this.relationCount = relationCount;
    }
}
