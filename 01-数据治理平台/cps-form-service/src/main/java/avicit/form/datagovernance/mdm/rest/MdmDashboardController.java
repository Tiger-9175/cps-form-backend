package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.mdm.service.MdmDashboardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * MDM 仪表盘 Controller
 *
 * <p>路由前缀：/api/form/mdm/dashboard
 * 覆盖：仪表盘汇总统计</p>
 *
 * @since 2026-08-07
 */
@RestController
@RequestMapping("/api/form/mdm/dashboard")
public class MdmDashboardController {

    private static final Logger log = LoggerFactory.getLogger(MdmDashboardController.class);

    @Autowired
    private MdmDashboardService dashboardService;

    @GetMapping("/summary")
    public ApiResponse<?> summary() {
        try {
            Map<String, Object> summary = dashboardService.getSummary();
            return ApiResponse.success(summary);
        } catch (Exception e) {
            log.error("查询 MDM 仪表盘汇总失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }
}
