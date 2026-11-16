package avicit.form.datagovernance.entity;

/**
 * API 调用趋势实体 (getCallTrend 查询结果)
 *
 * @author datagovernance Team
 */
public class ApiCallTrend {

    private String callDate;
    private Long callCount;

    public String getCallDate() { return callDate; }
    public void setCallDate(String callDate) { this.callDate = callDate; }

    public Long getCallCount() { return callCount; }
    public void setCallCount(Long callCount) { this.callCount = callCount; }
}
