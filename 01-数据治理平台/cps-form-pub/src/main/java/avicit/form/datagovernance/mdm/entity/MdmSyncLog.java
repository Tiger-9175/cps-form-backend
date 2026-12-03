package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 同步日志 (MDM_SYNC_LOG)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmSyncLog {

    private Long id;
    private Long sourceViewId;
    private Long domainId;
    private String syncType;
    private Long totalRows;
    private Long insertedRows;
    private Long updatedRows;
    private Long skippedRows;
    private Long failedRows;
    private String status;
    private String errorMsg;
    private String startTime;
    private String endTime;
    private String operator;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSourceViewId() { return sourceViewId; }
    public void setSourceViewId(Long sourceViewId) { this.sourceViewId = sourceViewId; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getSyncType() { return syncType; }
    public void setSyncType(String syncType) { this.syncType = syncType; }

    public Long getTotalRows() { return totalRows; }
    public void setTotalRows(Long totalRows) { this.totalRows = totalRows; }

    public Long getInsertedRows() { return insertedRows; }
    public void setInsertedRows(Long insertedRows) { this.insertedRows = insertedRows; }

    public Long getUpdatedRows() { return updatedRows; }
    public void setUpdatedRows(Long updatedRows) { this.updatedRows = updatedRows; }

    public Long getSkippedRows() { return skippedRows; }
    public void setSkippedRows(Long skippedRows) { this.skippedRows = skippedRows; }

    public Long getFailedRows() { return failedRows; }
    public void setFailedRows(Long failedRows) { this.failedRows = failedRows; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    @Override
    public String toString() {
        return "MdmSyncLog{" +
                "id=" + id +
                ", sourceViewId=" + sourceViewId +
                ", domainId=" + domainId +
                ", syncType='" + syncType + '\'' +
                ", totalRows=" + totalRows +
                ", insertedRows=" + insertedRows +
                ", updatedRows=" + updatedRows +
                ", skippedRows=" + skippedRows +
                ", failedRows=" + failedRows +
                ", status='" + status + '\'' +
                ", errorMsg='" + errorMsg + '\'' +
                ", startTime='" + startTime + '\'' +
                ", endTime='" + endTime + '\'' +
                ", operator='" + operator + '\'' +
                '}';
    }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
