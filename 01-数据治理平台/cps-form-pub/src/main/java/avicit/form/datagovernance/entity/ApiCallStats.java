package avicit.form.datagovernance.entity;

/**
 * API 调用统计实体 (getCallStats 查询结果)
 *
 * @author datagovernance Team
 */
public class ApiCallStats {

    private Long apiId;
    private Long totalCalls;
    private Long avgResponseMs;
    private String lastCallTime;
    private String apiName;
    private String apiPath;
    private String status;

    public Long getApiId() { return apiId; }
    public void setApiId(Long apiId) { this.apiId = apiId; }

    public Long getTotalCalls() { return totalCalls; }
    public void setTotalCalls(Long totalCalls) { this.totalCalls = totalCalls; }

    public Long getAvgResponseMs() { return avgResponseMs; }
    public void setAvgResponseMs(Long avgResponseMs) { this.avgResponseMs = avgResponseMs; }

    public String getLastCallTime() { return lastCallTime; }
    public void setLastCallTime(String lastCallTime) { this.lastCallTime = lastCallTime; }

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
