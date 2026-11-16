package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.ReferenceStatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 参考数据统计分析 Controller
 *
 * @author datagovernance Team
 * @since 2026-08-19
 */
@RestController
@RequestMapping("/api/form")
public class ReferenceStatsController {

    @Autowired
    private ReferenceStatsService statsService;

    /** 查询统计分析概览 */
    @GetMapping("/reference-stats/overview")
    public ApiResponse<Map<String, Object>> getOverview() {
        return ApiResponse.success(statsService.getOverview());
    }
}
