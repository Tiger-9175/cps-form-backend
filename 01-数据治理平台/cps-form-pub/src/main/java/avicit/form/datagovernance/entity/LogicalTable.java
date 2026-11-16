package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.util.List;

/**
 * 逻辑表 (DM_LOGICAL_TABLE)
 *
 * <p>三层建模体系第二层 — 逻辑表设计。
 * 由概念实体（{@link ConceptEntity}）派生或手动创建，
 * 使用抽象数据类型，不绑定 Oracle 物理类型。</p>
 *
 * <p>逻辑表在派生为物理模型时，自动转换为物理表（{@link ModelTable}），
 * 字段的抽象类型按映射规则转换为 Oracle 类型。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-12
 */
public class LogicalTable extends BaseEntity {

    /** 所属逻辑模型ID */
    private Long modelId;

    /** 源概念实体ID（派生来源，可为 null） */
    private Long sourceEntityId;

    /** 源概念实体名称（冗余字段） */
    private String sourceEntityName;

    /** 逻辑表名（如 flight_detail） */
    private String tableName;

    /** 表中文名 */
    private String tableAlias;

    /** 表描述 */
    private String description;

    /** 排序序号 */
    private Integer sortOrder;

    // === 关联数据（非持久化字段） ===

    /** 逻辑字段列表 */
    private List<LogicalField> fields;

    /** 逻辑标签列表（多标签挂载） */
    private List<LogicalTag> tags;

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

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTableAlias() {
        return tableAlias;
    }

    public void setTableAlias(String tableAlias) {
        this.tableAlias = tableAlias;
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

    public List<LogicalField> getFields() {
        return fields;
    }

    public void setFields(List<LogicalField> fields) {
        this.fields = fields;
    }

    public List<LogicalTag> getTags() {
        return tags;
    }

    public void setTags(List<LogicalTag> tags) {
        this.tags = tags;
    }
}
