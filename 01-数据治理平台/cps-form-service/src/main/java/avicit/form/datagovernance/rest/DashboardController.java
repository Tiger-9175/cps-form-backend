package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.IDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 仪表盘 Controller
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class DashboardController {

    @Autowired
    private IDashboardService dashboardService;

    /**
     * 获取仪表盘汇总数据（前端调用 /dashboard/summary）
     */
    @GetMapping("/dashboard/summary")
    public ApiResponse<Map<String, Object>> getSummary() {
        return ApiResponse.success(dashboardService.getSummary(null));
    }

    // 注：GET /dashboard/change-trend（变更趋势）已于 2026-09-01 下线：
    //   变更管理组（变更日志/影响分析）在前端 menuConfig 中整组 hidden，模块已取消，
    //   仪表盘「变更趋势（近30天）」图表、monitorService.getChangeTrend 一并移除，本接口无消费者。
    //   如需恢复变更模块，请一并恢复：DashboardController 端点 → IDashboardService → DashboardService
    //   → SchemaStatService → SchemaMonitorDao → SchemaMonitorMapper.getChangeTrend(Oracle/H2 两版) → ChangeTrend 实体。

    /**
     * 获取问题分布数据（前端调用 /dashboard/issue-distribution）
     */
    @GetMapping("/dashboard/issue-distribution")
    public ApiResponse<List<Map<String, Object>>> getIssueDistribution() {
        return ApiResponse.success(dashboardService.getIssueDistribution());
    }

    /**
     * 获取最近活动列表（前端调用 /dashboard/recent-activities）
     */
    @GetMapping("/dashboard/recent-activities")
    public ApiResponse<List<Map<String, Object>>> getRecentActivities() {
        return ApiResponse.success(dashboardService.getRecentActivities());
    }

    /**
     * 获取未配置外键的表（前端调用 /dashboard/missing-fk-tables）
     */
    @GetMapping("/dashboard/missing-fk-tables")
    public ApiResponse<List<Map<String, String>>> getMissingFkTables() {
        return ApiResponse.success(dashboardService.getMissingFKTables(null));
    }

    /**
     * 获取孤立表（前端调用 /dashboard/orphan-tables）
     */
    @GetMapping("/dashboard/orphan-tables")
    public ApiResponse<List<Map<String, String>>> getOrphanTables() {
        return ApiResponse.success(dashboardService.getOrphanTables(null));
    }
}
