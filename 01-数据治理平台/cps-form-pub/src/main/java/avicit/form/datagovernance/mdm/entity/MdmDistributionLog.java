package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 分发日志 (MDM_DISTRIBUTION_LOG)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmDistributionLog {

    private Long id;
    private Long configId;
    private Long recordId;
    private String recordCode;
    private String distTime;
    private String status;
    private Integer responseCode;
    private String responseBody;
    private String errorMsg;
    private Integer retryCount;

    // ===== 2026-11-23 补齐 =====
    /** 分发动作（PUBLISH 发布 / RESEND 重发 / RETRY 重试） */
    private String action;
    /** 耗时（毫秒） */
    private Long durationMs;
    /** HTTP 状态码（DB/文件目标为空） */
    private Integer httpStatus;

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

    public Long getConfigId() { return configId; }
    public void setConfigId(Long configId) { this.configId = configId; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public String getRecordCode() { return recordCode; }
    public void setRecordCode(String recordCode) { this.recordCode = recordCode; }

    public String getDistTime() { return distTime; }
    public void setDistTime(String distTime) { this.distTime = distTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getResponseCode() { return responseCode; }
    public void setResponseCode(Integer responseCode) { this.responseCode = responseCode; }

    public String getResponseBody() { return responseBody; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }

    @Override
    public String toString() {
        return "MdmDistributionLog{" +
                "id=" + id +
                ", configId=" + configId +
                ", recordId=" + recordId +
                ", recordCode='" + recordCode + '\'' +
                ", distTime='" + distTime + '\'' +
                ", status='" + status + '\'' +
                ", responseCode=" + responseCode +
                ", responseBody='" + responseBody + '\'' +
                ", errorMsg='" + errorMsg + '\'' +
                ", retryCount=" + retryCount +
                '}';
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public Integer getHttpStatus() { return httpStatus; }
    public void setHttpStatus(Integer httpStatus) { this.httpStatus = httpStatus; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
