package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.TemplateRequest;
import avicit.form.annotation.entity.AnTemplate;
import avicit.form.annotation.service.TemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 标注模板接口。 */
@RestController
@RequestMapping("/api/form/annotation/template")
public class TemplateController {

    @Autowired
    private TemplateService templateService;

    @GetMapping("/page")
    public ApiResponse<PageResult<AnTemplate>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(templateService.page(keyword, dataType, status, pageNum, pageSize));
    }

    @GetMapping("/list")
    public ApiResponse<List<AnTemplate>> list(
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false, defaultValue = "false") boolean onlyPublished) {
        return ApiResponse.success(templateService.list(dataType, onlyPublished));
    }

    @GetMapping("/{id}")
    public ApiResponse<AnTemplate> detail(@PathVariable Long id) {
        return ApiResponse.success(templateService.detail(id));
    }

    @PostMapping
    public ApiResponse<AnTemplate> create(@RequestBody TemplateRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(templateService.create(request), "模板已创建");
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody TemplateRequest request) {
        RequestContext.requireAdmin();
        templateService.update(id, request);
        return ApiResponse.success("模板已更新");
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<?> publish(@PathVariable Long id) {
        templateService.changeStatus(id, "PUBLISHED");
        return ApiResponse.success("模板已发布");
    }

    @PostMapping("/{id}/offline")
    public ApiResponse<?> offline(@PathVariable Long id) {
        templateService.changeStatus(id, "OFFLINE");
        return ApiResponse.success("模板已下线");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ApiResponse.success("模板已删除");
    }
}
