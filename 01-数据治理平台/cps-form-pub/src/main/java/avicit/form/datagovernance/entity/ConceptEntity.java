package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 概念实体 (DM_CONCEPT_ENTITY)
 *
 * <p>三层建模体系第一层 — 概念实体。
 * 代表业务中的一个核心对象（如：航班、旅客、机场、订单），
 * 是概念模型 ER 图中的节点。</p>
 *
 * <p>概念实体在派生为逻辑模型时，会自动转换为逻辑表（{@link LogicalTable}）。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class ConceptEntity extends BaseEntity {

    /** 所属概念模型ID */
    private Long modelId;

    /** 实体名称（中文，如"航班"） */
    private String entityName;

    /** 实体编码（英文，如 FLIGHT，用于代码生成和映射） */
    private String entityCode;

    /** 关联业务术语ID（可选，关联业务术语管理模块） */
    private Long businessTermId;

    /** 关联业务术语名称（冗余字段） */
    private String businessTermName;

    /** 实体描述 */
    private String description;

    /** 排序序号（控制 ER 图中的展示顺序） */
    private Integer sortOrder;

    // ==================== Getter / Setter ====================

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public String getEntityName() {
        return entityName;
    }

    public void setEntityName(String entityName) {
        this.entityName = entityName;
    }

    public String getEntityCode() {
        return entityCode;
    }

    public void setEntityCode(String entityCode) {
        this.entityCode = entityCode;
    }

    public Long getBusinessTermId() {
        return businessTermId;
    }

    public void setBusinessTermId(Long businessTermId) {
        this.businessTermId = businessTermId;
    }

    public String getBusinessTermName() {
        return businessTermName;
    }

    public void setBusinessTermName(String businessTermName) {
        this.businessTermName = businessTermName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
