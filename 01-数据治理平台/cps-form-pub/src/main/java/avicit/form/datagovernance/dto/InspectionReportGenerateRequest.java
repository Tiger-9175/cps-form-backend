package avicit.form.datagovernance.dto;

/**
 * 巡检报告生成 - 请求 DTO
 *
 * <p>用于 POST /api/form/inspection/generate 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class InspectionReportGenerateRequest {

    /** 巡检范围，可选，默认 ALL */
    private String scope;
    /** 日期范围，可选 */
    private String dateRange;

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    public String getDateRange() { return dateRange; }
    public void setDateRange(String dateRange) { this.dateRange = dateRange; }
}
