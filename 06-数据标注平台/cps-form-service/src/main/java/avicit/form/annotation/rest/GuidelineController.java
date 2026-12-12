package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.GuidelineRequest;
import avicit.form.annotation.entity.AnGuideline;
import avicit.form.annotation.service.GuidelineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** 标注规范接口。 */
@RestController
@RequestMapping("/api/form/annotation/guideline")
public class GuidelineController {

    @Autowired
    private GuidelineService guidelineService;

    @GetMapping("/page")
    public ApiResponse<PageResult<AnGuideline>> page(
            @RequestParam(required = false) Long templateId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(guidelineService.page(templateId, status, keyword, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<AnGuideline> detail(@PathVariable Long id) {
        return ApiResponse.success(guidelineService.detail(id));
    }

    @PostMapping
    public ApiResponse<AnGuideline> create(@RequestBody GuidelineRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(guidelineService.create(request), "规范已创建");
    }

    @PutMapping("/{id}")
    public ApiResponse<AnGuideline> update(@PathVariable Long id, @RequestBody GuidelineRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(guidelineService.update(id, request), "规范已保存");
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<?> publish(@PathVariable Long id) {
        RequestContext.requireAdmin();
        guidelineService.publish(id);
        return ApiResponse.success("规范已发布");
    }

    @PostMapping("/{id}/offline")
    public ApiResponse<?> offline(@PathVariable Long id) {
        RequestContext.requireAdmin();
        guidelineService.offline(id);
        return ApiResponse.success("规范已下线");
    }
}
