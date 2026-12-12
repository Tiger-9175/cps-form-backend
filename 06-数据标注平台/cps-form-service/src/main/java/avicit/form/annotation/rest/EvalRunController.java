package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.EvalPredictRequest;
import avicit.form.annotation.dto.EvalRunRequest;
import avicit.form.annotation.entity.AnEvalRun;
import avicit.form.annotation.service.EvalRunService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 评测运行与报告接口。 */
@RestController
@RequestMapping("/api/form/annotation")
public class EvalRunController {

    @Autowired
    private EvalRunService evalRunService;

    @PostMapping("/eval-set/{id}/runs")
    public ApiResponse<Map<String, Object>> create(@PathVariable Long id,
                                                   @RequestBody EvalRunRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(evalRunService.create(id, request), "评测已登记");
    }

    @PostMapping("/eval-set/{id}/runs/auto")
    public ApiResponse<Map<String, Object>> auto(@PathVariable Long id,
                                                 @RequestBody EvalPredictRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(evalRunService.autoRun(id, request), "自动评分完成");
    }

    @GetMapping("/eval-set/{id}/runs")
    public ApiResponse<List<AnEvalRun>> list(@PathVariable Long id) {
        return ApiResponse.success(evalRunService.list(id));
    }

    @GetMapping("/eval-run/{runId}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long runId) {
        return ApiResponse.success(evalRunService.detail(runId));
    }

    @GetMapping("/eval-run/{runId}/report")
    public ApiResponse<Map<String, Object>> report(@PathVariable Long runId) {
        return ApiResponse.success(evalRunService.report(runId));
    }

    @DeleteMapping("/eval-run/{runId}")
    public ApiResponse<String> delete(@PathVariable Long runId) {
        RequestContext.requireAdmin();
        evalRunService.delete(runId);
        return ApiResponse.success("评测运行已删除");
    }
}
