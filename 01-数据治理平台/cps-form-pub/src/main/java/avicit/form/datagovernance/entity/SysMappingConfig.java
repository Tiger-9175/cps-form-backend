package avicit.form.datagovernance.entity;

/**
 * 系统映射配置实体 (SYS_MAPPING_CONFIG)
 *
 * <p>记录本项目表与公司HR/权限系统表字段的对应关系，指导 DBA 编写同步 JOB。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysMappingConfig {

    private Long id;
    private String localTable;
    private String localColumn;
    private String extSystem;       // HR / PERM / SSO
    private String extTable;
    private String extColumn;
    private String syncDirection;   // HR->LOCAL / LOCAL->HR / BIDIRECTIONAL
    private String syncFrequency;   // REALTIME / HOURLY / DAILY / WEEKLY / MANUAL
    private Integer syncPriority;
    private java.util.Date lastSyncTime;
    private String lastSyncStatus;  // SUCCESS / FAILED / PENDING
    private String status;          // ACTIVE / DISABLED

    private java.util.Date createTime;
    private java.util.Date updateTime;
    private String remark;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLocalTable() { return localTable; }
    public void setLocalTable(String localTable) { this.localTable = localTable; }

    public String getLocalColumn() { return localColumn; }
    public void setLocalColumn(String localColumn) { this.localColumn = localColumn; }

    public String getExtSystem() { return extSystem; }
    public void setExtSystem(String extSystem) { this.extSystem = extSystem; }

    public String getExtTable() { return extTable; }
    public void setExtTable(String extTable) { this.extTable = extTable; }

    public String getExtColumn() { return extColumn; }
    public void setExtColumn(String extColumn) { this.extColumn = extColumn; }

    public String getSyncDirection() { return syncDirection; }
    public void setSyncDirection(String syncDirection) { this.syncDirection = syncDirection; }

    public String getSyncFrequency() { return syncFrequency; }
    public void setSyncFrequency(String syncFrequency) { this.syncFrequency = syncFrequency; }

    public Integer getSyncPriority() { return syncPriority; }
    public void setSyncPriority(Integer syncPriority) { this.syncPriority = syncPriority; }

    public java.util.Date getLastSyncTime() { return lastSyncTime; }
    public void setLastSyncTime(java.util.Date lastSyncTime) { this.lastSyncTime = lastSyncTime; }

    public String getLastSyncStatus() { return lastSyncStatus; }
    public void setLastSyncStatus(String lastSyncStatus) { this.lastSyncStatus = lastSyncStatus; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }

    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date updateTime) { this.updateTime = updateTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
