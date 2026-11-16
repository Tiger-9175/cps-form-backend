package avicit.form.datagovernance.dto;

/**
 * 表信息 - 响应 DTO
 *
 * <p>包含所有字段（含 id/createTime/updateTime/createBy/updateBy）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableInfoResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 物理表名 */
    private String tableName;

    /** 中文名 */
    private String tableCnName;

    /** 业务域ID */
    private Long domainId;

    /** 域名 */
    private String domainName;

    /** 域编码 */
    private String domainCode;

    /** 表空间 */
    private String tablespace;

    /** 负责人 */
    private String ownerUser;

    /** 更新频率 */
    private String updateFrequency;

    /** 数据量 */
    private String dataVolume;

    /** 敏感级别 */
    private String sensitiveLevel;

    /** 描述 */
    private String description;

    /** 标签JSON */
    private String tags;

    /** 行数 */
    private Long rowCount;

    /** 审批状态:APPROVED/PENDING/REJECTED */
    private String approveStatus;

    /** 生命周期:PRODUCTION/UAT/DEV/ARCHIVED */
    private String lifecycle;

    /** 热度评分 */
    private Integer hotScore;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTableCnName() { return tableCnName; }
    public void setTableCnName(String tableCnName) { this.tableCnName = tableCnName; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getDomainCode() { return domainCode; }
    public void setDomainCode(String domainCode) { this.domainCode = domainCode; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getOwnerUser() { return ownerUser; }
    public void setOwnerUser(String ownerUser) { this.ownerUser = ownerUser; }

    public String getUpdateFrequency() { return updateFrequency; }
    public void setUpdateFrequency(String updateFrequency) { this.updateFrequency = updateFrequency; }

    public String getDataVolume() { return dataVolume; }
    public void setDataVolume(String dataVolume) { this.dataVolume = dataVolume; }

    public String getSensitiveLevel() { return sensitiveLevel; }
    public void setSensitiveLevel(String sensitiveLevel) { this.sensitiveLevel = sensitiveLevel; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public Long getRowCount() { return rowCount; }
    public void setRowCount(Long rowCount) { this.rowCount = rowCount; }

    public String getApproveStatus() { return approveStatus; }
    public void setApproveStatus(String approveStatus) { this.approveStatus = approveStatus; }

    public String getLifecycle() { return lifecycle; }
    public void setLifecycle(String lifecycle) { this.lifecycle = lifecycle; }

    public Integer getHotScore() { return hotScore; }
    public void setHotScore(Integer hotScore) { this.hotScore = hotScore; }

}