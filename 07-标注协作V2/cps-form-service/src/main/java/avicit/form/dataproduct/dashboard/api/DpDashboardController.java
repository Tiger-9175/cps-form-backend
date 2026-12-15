package avicit.form.dataproduct.dashboard.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.dashboard.application.DpDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 运营看板接口：任务、样本、质检、成本与消费方指标。
 */
@RestController
@RequestMapping("/api/form/dp")
public class DpDashboardController {

    @Autowired
    private DpDashboardService dashboardService;

    @GetMapping("/dashboard/overview")
    public DpApiResponse<Map<String, Object>> overview(
            @RequestParam(required = false) Integer days,
            @RequestParam(required = false) Integer top) {
        return DpApiResponse.success(dashboardService.overview(days, top));
    }
}
