package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 运营看板接口。 */
@RestController
@RequestMapping("/api/form/annotation/stats")
public class StatsController {

    @Autowired
    private StatsService statsService;

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.success(statsService.overview());
    }

    @GetMapping("/trend")
    public ApiResponse<List<Map<String, Object>>> trend(
            @RequestParam(required = false, defaultValue = "14") Integer days) {
        return ApiResponse.success(statsService.trend(days));
    }

    @GetMapping("/type-distribution")
    public ApiResponse<List<Map<String, Object>>> typeDistribution() {
        return ApiResponse.success(statsService.typeDistribution());
    }

    @GetMapping("/top-annotators")
    public ApiResponse<List<Map<String, Object>>> topAnnotators(
            @RequestParam(required = false, defaultValue = "5") Integer limit) {
        return ApiResponse.success(statsService.topAnnotators(limit));
    }

    @GetMapping("/task-status")
    public ApiResponse<List<Map<String, Object>>> taskStatus() {
        return ApiResponse.success(statsService.taskStatus());
    }
}
