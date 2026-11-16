package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 逻辑关系 (DM_LOGICAL_RELATION)
 *
 * <p>三层建模体系第二层 — 逻辑表间的引用关系。
 * 由概念实体关系（{@link ConceptRelation}）派生或手动定义，
 * 描述逻辑表之间通过字段的引用完整性。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class LogicalRelation extends BaseEntity {

    /** 所属逻辑模型ID */
    private Long modelId;

    /** 源表ID（外键所在表） */
    private Long sourceTableId;

    /** 源表名（冗余字段） */
    private String sourceTableName;

    /** 源字段ID（外键字段） */
    private Long sourceFieldId;

    /** 源字段名（冗余字段） */
    private String sourceFieldName;

    /** 目标表ID（被引用表） */
    private Long targetTableId;

    /** 目标表名（冗余字段） */
    private String targetTableName;

    /** 目标字段ID（被引用字段，通常是主键） */
    private Long targetFieldId;

    /** 目标字段名（冗余字段） */
    private String targetFieldName;

    /** 关系类型：FOREIGN_KEY（外键）/ LOGICAL_REF（逻辑引用，无物理约束） */
    private String relationType;

    /** 关系名称 */
    private String relationName;

    /** 关系描述 */
    private String description;

    // ==================== Getter / Setter ====================

    public Long getModelId() {
        return modelId;
    }

    public void setModelId(Long modelId) {
        this.modelId = modelId;
    }

    public Long getSourceTableId() {
        return sourceTableId;
    }

    public void setSourceTableId(Long sourceTableId) {
        this.sourceTableId = sourceTableId;
    }

    public String getSourceTableName() {
        return sourceTableName;
    }

    public void setSourceTableName(String sourceTableName) {
        this.sourceTableName = sourceTableName;
    }

    public Long getSourceFieldId() {
        return sourceFieldId;
    }

    public void setSourceFieldId(Long sourceFieldId) {
        this.sourceFieldId = sourceFieldId;
    }

    public String getSourceFieldName() {
        return sourceFieldName;
    }

    public void setSourceFieldName(String sourceFieldName) {
        this.sourceFieldName = sourceFieldName;
    }

    public Long getTargetTableId() {
        return targetTableId;
    }

    public void setTargetTableId(Long targetTableId) {
        this.targetTableId = targetTableId;
    }

    public String getTargetTableName() {
        return targetTableName;
    }

    public void setTargetTableName(String targetTableName) {
        this.targetTableName = targetTableName;
    }

    public Long getTargetFieldId() {
        return targetFieldId;
    }

    public void setTargetFieldId(Long targetFieldId) {
        this.targetFieldId = targetFieldId;
    }

    public String getTargetFieldName() {
        return targetFieldName;
    }

    public void setTargetFieldName(String targetFieldName) {
        this.targetFieldName = targetFieldName;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
