package avicit.form.datagovernance.entity;

/**
 * 模型版本快照实体 (DM_MODEL_VERSION)
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
public class ModelVersion {

    private Long id;
    /** 所属模型ID */
    private Long modelId;
    /** 版本号 */
    private Integer versionNo;
    /** 生成的 DDL 语句 */
    private String ddlSql;
    /** 模型快照（JSON格式含完整表/字段定义） */
    private String snapshotJson;
    /** 变更说明 */
    private String changeDesc;
    /** 创建人 */
    private String createdBy;
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getModelId() { return modelId; }
    public void setModelId(Long modelId) { this.modelId = modelId; }

    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }

    public String getDdlSql() { return ddlSql; }
    public void setDdlSql(String ddlSql) { this.ddlSql = ddlSql; }

    public String getSnapshotJson() { return snapshotJson; }
    public void setSnapshotJson(String snapshotJson) { this.snapshotJson = snapshotJson; }

    public String getChangeDesc() { return changeDesc; }
    public void setChangeDesc(String changeDesc) { this.changeDesc = changeDesc; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
