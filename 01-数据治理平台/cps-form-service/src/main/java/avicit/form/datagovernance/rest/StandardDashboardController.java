package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.StandardDashboardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 标准仪表盘控制器
 *
 * <p>提供标准概览仪表盘所需的汇总统计、图表数据和最近活动。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@RestController
@RequestMapping("/api/form")
public class StandardDashboardController {

    private static final Logger log = LoggerFactory.getLogger(StandardDashboardController.class);

    @Autowired
    private StandardDashboardService dashboardService;

    /**
     * 仪表盘汇总统计
     *
     * <p>GET /api/form/standard-dashboard/summary</p>
     * <p>返回: { catalogCount, itemCount, bindingCount, complianceRate }</p>
     */
    @GetMapping("/standard-dashboard/summary")
    public ApiResponse<Map<String, Object>> getSummary() {
        log.debug("GET /api/form/standard-dashboard/summary");
        Map<String, Object> summary = dashboardService.getSummary();
        return ApiResponse.success(summary);
    }

    /**
     * 仪表盘图表数据
     *
     * <p>GET /api/form/standard-dashboard/charts</p>
     * <p>返回: { typeDistribution, severityDistribution, complianceTrend }</p>
     */
    @GetMapping("/standard-dashboard/charts")
    public ApiResponse<Map<String, Object>> getCharts() {
        log.debug("GET /api/form/standard-dashboard/charts");
        Map<String, Object> charts = dashboardService.getChartData();
        return ApiResponse.success(charts);
    }

    /**
     * 最近活动列表
     *
     * <p>GET /api/form/standard-dashboard/activities</p>
     */
    @GetMapping("/standard-dashboard/activities")
    public ApiResponse<List<Map<String, Object>>> getActivities() {
        log.debug("GET /api/form/standard-dashboard/activities");
        List<Map<String, Object>> activities = dashboardService.getRecentActivities();
        return ApiResponse.success(activities);
    }
}
