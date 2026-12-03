package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 源视图定义 (MDM_SOURCE_VIEW)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmSourceView {

    private Long id;
    private Long domainId;
    private String viewName;
    private String sourceSql;
    private String description;
    private String keyField;
    private String lastSyncTime;
    private Long lastSyncRowCount;
    private String lastSyncStatus;
    private String lastSyncError;
    private Integer enabled;
    private String createTime;
    private String updateTime;
    private String createBy;
    private String updateBy;

    // ===== 2026-11-23 补齐 =====
    /** 同步模式：FULL 全量 / INCREMENTAL 增量 */
    private String syncMode;
    /** 增量字段（如 UPDATE_TIME） */
    private String incrementalField;
    /** 上次同步的水位值 */
    private String lastSyncValue;
    /** 定时表达式 */
    private String cronExpression;

    /** 字段映射版本号（该视图当前生效的映射是第几版） */
    private Integer mappingVersion;


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getViewName() { return viewName; }
    public void setViewName(String viewName) { this.viewName = viewName; }

    public String getSourceSql() { return sourceSql; }
    public void setSourceSql(String sourceSql) { this.sourceSql = sourceSql; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getKeyField() { return keyField; }
    public void setKeyField(String keyField) { this.keyField = keyField; }

    public String getLastSyncTime() { return lastSyncTime; }
    public void setLastSyncTime(String lastSyncTime) { this.lastSyncTime = lastSyncTime; }

    public Long getLastSyncRowCount() { return lastSyncRowCount; }
    public void setLastSyncRowCount(Long lastSyncRowCount) { this.lastSyncRowCount = lastSyncRowCount; }

    public String getLastSyncStatus() { return lastSyncStatus; }
    public void setLastSyncStatus(String lastSyncStatus) { this.lastSyncStatus = lastSyncStatus; }

    public String getLastSyncError() { return lastSyncError; }
    public void setLastSyncError(String lastSyncError) { this.lastSyncError = lastSyncError; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    @Override
    public String toString() {
        return "MdmSourceView{" +
                "id=" + id +
                ", domainId=" + domainId +
                ", viewName='" + viewName + '\'' +
                ", sourceSql='" + sourceSql + '\'' +
                ", description='" + description + '\'' +
                ", keyField='" + keyField + '\'' +
                ", lastSyncTime='" + lastSyncTime + '\'' +
                ", lastSyncRowCount=" + lastSyncRowCount +
                ", lastSyncStatus='" + lastSyncStatus + '\'' +
                ", lastSyncError='" + lastSyncError + '\'' +
                ", enabled=" + enabled +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                ", createBy='" + createBy + '\'' +
                ", updateBy='" + updateBy + '\'' +
                '}';
    }

    public String getSyncMode() { return syncMode; }
    public void setSyncMode(String syncMode) { this.syncMode = syncMode; }

    public String getIncrementalField() { return incrementalField; }
    public void setIncrementalField(String incrementalField) { this.incrementalField = incrementalField; }

    public String getLastSyncValue() { return lastSyncValue; }
    public void setLastSyncValue(String lastSyncValue) { this.lastSyncValue = lastSyncValue; }

    public String getCronExpression() { return cronExpression; }
    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }

    public Integer getMappingVersion() { return mappingVersion; }
    public void setMappingVersion(Integer mappingVersion) { this.mappingVersion = mappingVersion; }
}
