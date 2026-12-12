package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.EvalCaseRequest;
import avicit.form.annotation.dto.EvalSetRequest;
import avicit.form.annotation.entity.AnEvalSet;
import avicit.form.annotation.service.EvalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 评测集接口。 */
@RestController
@RequestMapping("/api/form/annotation/eval-set")
public class EvalController {

    @Autowired
    private EvalService evalService;

    @GetMapping("/page")
    public ApiResponse<PageResult<AnEvalSet>> page(
            @RequestParam(required = false) String evalType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(evalService.page(evalType, status, keyword, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.success(evalService.detail(id));
    }

    @PostMapping
    public ApiResponse<AnEvalSet> create(@RequestBody EvalSetRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(evalService.create(request), "评测集已创建");
    }

    @PostMapping("/{id}/cases")
    public ApiResponse<?> addCases(@PathVariable Long id, @RequestBody List<EvalCaseRequest> requests) {
        RequestContext.requireAdmin();
        int added = evalService.addCases(id, requests);
        return ApiResponse.success("已追加 " + added + " 条用例");
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<?> publish(@PathVariable Long id) {
        RequestContext.requireAdmin();
        evalService.publish(id);
        return ApiResponse.success("评测集已发布");
    }

    @PostMapping("/{id}/offline")
    public ApiResponse<?> offline(@PathVariable Long id) {
        RequestContext.requireAdmin();
        evalService.offline(id);
        return ApiResponse.success("评测集已下线");
    }
}
