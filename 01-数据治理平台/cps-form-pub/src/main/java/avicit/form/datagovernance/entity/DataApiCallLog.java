package avicit.form.datagovernance.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * API 调用日志实体 (DATA_API_CALL_LOG)
 *
 * @author datagovernance Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DataApiCallLog {

    private Long id;
    private Long apiId;
    private String caller;
    private String callerIp;
    private String callTime;
    private Long responseMs;
    private Integer statusCode;
    private Long rowCount;
    private String queryParams;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getApiId() { return apiId; }
    public void setApiId(Long apiId) { this.apiId = apiId; }

    public String getCaller() { return caller; }
    public void setCaller(String caller) { this.caller = caller; }

    public String getCallerIp() { return callerIp; }
    public void setCallerIp(String callerIp) { this.callerIp = callerIp; }

    public String getCallTime() { return callTime; }
    public void setCallTime(String callTime) { this.callTime = callTime; }

    public Long getResponseMs() { return responseMs; }
    public void setResponseMs(Long responseMs) { this.responseMs = responseMs; }

    public Integer getStatusCode() { return statusCode; }
    public void setStatusCode(Integer statusCode) { this.statusCode = statusCode; }

    public Long getRowCount() { return rowCount; }
    public void setRowCount(Long rowCount) { this.rowCount = rowCount; }

    public String getQueryParams() { return queryParams; }
    public void setQueryParams(String queryParams) { this.queryParams = queryParams; }

    @Override
    public String toString() {
        return "DataApiCallLog{" +
                "id=" + id +
                ", apiId=" + apiId +
                ", caller='" + caller + '\'' +
                ", callerIp='" + callerIp + '\'' +
                ", callTime='" + callTime + '\'' +
                ", responseMs=" + responseMs +
                ", statusCode=" + statusCode +
                ", rowCount=" + rowCount +
                ", queryParams='" + queryParams + '\'' +
                '}';
    }
}
