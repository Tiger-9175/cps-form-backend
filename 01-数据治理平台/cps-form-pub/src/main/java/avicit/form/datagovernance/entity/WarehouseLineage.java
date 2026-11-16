package avicit.form.datagovernance.entity;

/**
 * 数仓分层血缘实体 (WAREHOUSE_LINEAGE)
 *
 * <p>存储 ETL 任务级别的表级+列级血缘关系。
 * 支持 SQL 自动解析采集（AUTO_PARSE）和人工配置（MANUAL）双轨。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
public class WarehouseLineage {

    private Long id;
    /** 源表ID（关联 TABLE_BUSINESS_META.ID） */
    private Long sourceTableId;
    /** 源表名（上游/数据来源） */
    private String sourceTable;
    /** 目标表ID（关联 TABLE_BUSINESS_META.ID） */
    private Long targetTableId;
    /** 目标表名（下游/数据产出） */
    private String targetTable;
    /** 源表分层（ODS/DWD/DWS/DIM/ADS） */
    private String sourceLayer;
    /** 目标表分层（ODS/DWD/DWS/DIM/ADS） */
    private String targetLayer;
    /** 关系类型：ETL/VIEW/PROCEDURE/SQL_PARSE/MANUAL */
    private String relationType;
    /** ETL 任务名称 */
    private String taskName;
    /** 列级映射（JSON）：[{"sourceCol":"col_a","targetCol":"col_b"}] */
    private String columnMapping;
    /** 置信度（0-1） */
    private Double confidence;
    /** 来源：AUTO_PARSE/MANUAL/FK_INFER/NAME_INFER */
    private String source;
    /** 备注 */
    private String remark;
    /** 是否有效（1是/0否） */
    private Integer isValid;
    /** 是否已验证（1是/0否，人工确认后置1） */
    private Integer isVerified;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;

    // ====== Getter / Setter ======

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSourceTableId() { return sourceTableId; }
    public void setSourceTableId(Long sourceTableId) { this.sourceTableId = sourceTableId; }

    public String getSourceTable() { return sourceTable; }
    public void setSourceTable(String sourceTable) { this.sourceTable = sourceTable; }

    public Long getTargetTableId() { return targetTableId; }
    public void setTargetTableId(Long targetTableId) { this.targetTableId = targetTableId; }

    public String getTargetTable() { return targetTable; }
    public void setTargetTable(String targetTable) { this.targetTable = targetTable; }

    public String getSourceLayer() { return sourceLayer; }
    public void setSourceLayer(String sourceLayer) { this.sourceLayer = sourceLayer; }

    public String getTargetLayer() { return targetLayer; }
    public void setTargetLayer(String targetLayer) { this.targetLayer = targetLayer; }

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getColumnMapping() { return columnMapping; }
    public void setColumnMapping(String columnMapping) { this.columnMapping = columnMapping; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Integer getIsValid() { return isValid; }
    public void setIsValid(Integer isValid) { this.isValid = isValid; }

    public Integer getIsVerified() { return isVerified; }
    public void setIsVerified(Integer isVerified) { this.isVerified = isVerified; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
