package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 表关系配置实体 (TABLE_RELATION_CONFIG)
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p>字段映射与权威 DDL（00-init-all.sql）严格对齐，2026-07-29 P0 修复：
 * 移除 DDL 中不存在的 creator/isCross/remark 字段（标注 @Deprecated 避免破坏调用方），
 * 新增 DDL 中存在但原实体未映射的 keyName/source/relationType/description 字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableRelationConfig extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 子表名（DDL 列：CHILD_TABLE） */
    private String childTable;

    /** 子表字段（DDL 列：CHILD_COLUMN） */
    private String childColumn;

    /** 子表空间（DDL 列：CHILD_TABLESPACE） */
    private String childTablespace;

    /** 父表名（DDL 列：PARENT_TABLE） */
    private String parentTable;

    /** 父表字段（DDL 列：PARENT_COLUMN） */
    private String parentColumn;

    /** 父表空间（DDL 列：PARENT_TABLESPACE） */
    private String parentTablespace;

    /** 状态:APPROVED/PENDING/REJECTED/DELETED（DDL 列：STATUS） */
    private String status;

    /** 置信度（DDL 列：CONFIDENCE） */
    private Double confidence;

    /** 发现时间（DDL 列：DISCOVER_TIME） */
    private String discoverTime;

    /** 关系键名/外键约束名（DDL 列：KEY_NAME） */
    private String keyName;

    /** 关系来源：MANUAL/AUTO_DISCOVER（DDL 列：SOURCE） */
    private String source;

    /** 关系类型（DDL 列：RELATION_TYPE） */
    private String relationType;

    /** 描述（DDL 列：DESCRIPTION） */
    private String description;

    /** @deprecated DDL 无 CREATOR 列，请使用 BaseEntity.createBy */
    @Deprecated
    private String creator;

    /** @deprecated DDL 无 IS_CROSS 列，跨表空间判定应由应用层根据 childTablespace/parentTablespace 计算 */
    @Deprecated
    private Integer isCross;

    /** @deprecated DDL 无 REMARK 列，请使用 description 字段 */
    @Deprecated
    private String remark;

    public String getChildTable() { return childTable; }
    public void setChildTable(String childTable) { this.childTable = childTable; }

    public String getChildColumn() { return childColumn; }
    public void setChildColumn(String childColumn) { this.childColumn = childColumn; }

    public String getChildTablespace() { return childTablespace; }
    public void setChildTablespace(String childTablespace) { this.childTablespace = childTablespace; }

    public String getParentTable() { return parentTable; }
    public void setParentTable(String parentTable) { this.parentTable = parentTable; }

    public String getParentColumn() { return parentColumn; }
    public void setParentColumn(String parentColumn) { this.parentColumn = parentColumn; }

    public String getParentTablespace() { return parentTablespace; }
    public void setParentTablespace(String parentTablespace) { this.parentTablespace = parentTablespace; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getDiscoverTime() { return discoverTime; }
    public void setDiscoverTime(String discoverTime) { this.discoverTime = discoverTime; }

    public String getKeyName() { return keyName; }
    public void setKeyName(String keyName) { this.keyName = keyName; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    /** @deprecated DDL 无 CREATOR 列，查询时不会被填充 */
    @Deprecated
    public String getCreator() { return creator; }
    @Deprecated
    public void setCreator(String creator) { this.creator = creator; }

    /** @deprecated DDL 无 IS_CROSS 列，查询时不会被填充 */
    @Deprecated
    public Integer getIsCross() { return isCross; }
    @Deprecated
    public void setIsCross(Integer isCross) { this.isCross = isCross; }

    /** @deprecated DDL 无 REMARK 列，查询时不会被填充 */
    @Deprecated
    public String getRemark() { return remark; }
    @Deprecated
    public void setRemark(String remark) { this.remark = remark; }

}