package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.DashboardService;
import avicit.form.datagovernance.service.SchemaMonitorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 合规审计报告控制器。
 *
 * <p>提供按周期（WEEK / MONTH / QUARTER）统计变更、质量、关系、表的审计报告接口。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-15
 */
@RestController
@RequestMapping("/api/form/dg-report")
public class ReportController {

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private SchemaMonitorService schemaMonitorService;

    /**
     * 获取合规审计报告（并行查询优化版）。
     *
     * @param period 统计周期："QUARTER"=90天，"MONTH"=30天，默认为7天
     * @return 包含变更统计、质量统计、关系统计、表统计的报告数据
     */
    @GetMapping("/audit")
    public ApiResponse<Map<String, Object>> getAuditReport(@RequestParam(required = false) String period) {
        return ApiResponse.success(schemaMonitorService.getAuditReport(period));
    }
}
