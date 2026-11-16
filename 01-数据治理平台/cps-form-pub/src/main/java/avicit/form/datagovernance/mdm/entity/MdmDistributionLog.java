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
}
