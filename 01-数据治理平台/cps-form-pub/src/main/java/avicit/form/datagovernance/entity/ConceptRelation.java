package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 概念实体关系 (DM_CONCEPT_RELATION)
 *
 * <p>三层建模体系第一层 — 实体间关系定义。
 * 描述两个概念实体之间的业务关联，是概念模型 ER 图中的连线。</p>
 *
 * <p>支持的关系类型：</p>
 * <ul>
 *   <li>ONE_TO_ONE (1:1) — 一对一</li>
 *   <li>ONE_TO_MANY (1:N) — 一对多</li>
 *   <li>MANY_TO_MANY (M:N) — 多对多</li>
 * </ul>
 *
 * <p>概念关系在派生为逻辑模型时，会自动转换为逻辑外键关系（{@link LogicalRelation}）。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class ConceptRelation extends BaseEntity {

    /** 所属概念模型ID */
    private Long modelId;

    /** 源实体ID（关系起点） */
    private Long sourceEntityId;

    /** 源实体名称（冗余字段，用于 ER 图展示） */
    private String sourceEntityName;

    /** 目标实体ID（关系终点） */
    private Long targetEntityId;

    /** 目标实体名称（冗余字段） */
    private String targetEntityName;

    /** 关系类型：ONE_TO_ONE / ONE_TO_MANY / MANY_TO_MANY */
    private String relationType;

    /** 关系名称（如"航班包含航段"） */
    private String relationName;

    /** 基数描述（如 "1:N"、"M:N"） */
    private String cardinality;

    /** 关系描述 */
    private String description;

    // ==================== Getter / Setter ====================

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public Long getSourceEntityId() {
        return sourceEntityId;
    }

    public void setSourceEntityId(Long sourceEntityId) {
        this.sourceEntityId = sourceEntityId;
    }

    public String getSourceEntityName() {
        return sourceEntityName;
    }

    public void setSourceEntityName(String sourceEntityName) {
        this.sourceEntityName = sourceEntityName;
    }

    public Long getTargetEntityId() {
        return targetEntityId;
    }

    public void setTargetEntityId(Long targetEntityId) {
        this.targetEntityId = targetEntityId;
    }

    public String getTargetEntityName() {
        return targetEntityName;
    }

    public void setTargetEntityName(String targetEntityName) {
        this.targetEntityName = targetEntityName;
    }

    public String getRelationType() {
        return relationType;
    }

    public void setRelationType(String relationType) {
        this.relationType = relationType;
    }

    public String getRelationName() {
        return relationName;
    }

    public void setRelationName(String relationName) {
        this.relationName = relationName;
    }

    public String getCardinality() {
        return cardinality;
    }

    public void setCardinality(String cardinality) {
        this.cardinality = cardinality;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
