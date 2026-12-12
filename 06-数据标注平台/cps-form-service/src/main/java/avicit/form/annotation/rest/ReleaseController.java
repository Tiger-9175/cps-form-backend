package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.ReleaseRequest;
import avicit.form.annotation.entity.AnDatasetRelease;
import avicit.form.annotation.entity.AnExportJob;
import avicit.form.annotation.service.ExportService;
import avicit.form.annotation.service.ReleaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 数据集发布与导出接口。 */
@RestController
@RequestMapping("/api/form/annotation")
public class ReleaseController {

    @Autowired
    private ReleaseService releaseService;

    @Autowired
    private ExportService exportService;

    @GetMapping("/release/page")
    public ApiResponse<PageResult<AnDatasetRelease>> page(
            @RequestParam(required = false) String releaseType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(releaseService.page(releaseType, status, keyword, pageNum, pageSize));
    }

    @GetMapping("/release/{id}")
    public ApiResponse<AnDatasetRelease> detail(@PathVariable Long id) {
        return ApiResponse.success(releaseService.detail(id));
    }

    @PostMapping("/release")
    public ApiResponse<AnDatasetRelease> create(@RequestBody ReleaseRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(releaseService.create(request), "发布物已创建");
    }

    @PostMapping("/release/{id}/build")
    public ApiResponse<AnDatasetRelease> build(@PathVariable Long id) {
        RequestContext.requireAdmin();
        return ApiResponse.success(releaseService.build(id), "统计、划分与 manifest 已生成");
    }

    @PostMapping("/release/{id}/publish")
    public ApiResponse<?> publish(@PathVariable Long id) {
        RequestContext.requireAdmin();
        releaseService.publish(id);
        return ApiResponse.success("已发布");
    }

    @PostMapping("/release/{id}/deprecate")
    public ApiResponse<?> deprecate(@PathVariable Long id) {
        RequestContext.requireAdmin();
        releaseService.deprecate(id);
        return ApiResponse.success("已废弃");
    }

    @GetMapping("/release/{id}/manifest")
    public ApiResponse<Map<String, Object>> manifest(@PathVariable Long id) {
        return ApiResponse.success(releaseService.manifest(id));
    }

    @PostMapping("/release/{id}/export")
    public ApiResponse<AnExportJob> export(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, String> body) {
        RequestContext.requireAdmin();
        String format = body == null ? null : body.get("format");
        return ApiResponse.success(exportService.export(id, format), "导出完成");
    }

    @GetMapping("/export/{jobId}")
    public ApiResponse<AnExportJob> job(@PathVariable Long jobId) {
        return ApiResponse.success(exportService.job(jobId));
    }

    @GetMapping("/export/page")
    public ApiResponse<PageResult<AnExportJob>> exportPage(
            @RequestParam(required = false) Long releaseId,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        RequestContext.requireAdmin();
        return ApiResponse.page(exportService.page(releaseId, pageNum, pageSize));
    }
}
