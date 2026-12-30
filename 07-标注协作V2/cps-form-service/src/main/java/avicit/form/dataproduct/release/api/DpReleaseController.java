package avicit.form.dataproduct.release.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.release.application.DpReleaseService;
import avicit.form.dataproduct.release.domain.DpExportJob;
import avicit.form.dataproduct.release.domain.DpRelease;
import avicit.form.dataproduct.release.dto.DpReleaseItemView;
import avicit.form.dataproduct.release.dto.DpReleaseRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 发布物 / 导出接口。 */
@RestController
@RequestMapping("/api/form/dp/releases")
public class DpReleaseController {

    @Autowired
    private DpReleaseService releaseService;

    @GetMapping
    public DpApiResponse<DpPageResult<DpRelease>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String releaseType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(releaseService.page(keyword, releaseType, status, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public DpApiResponse<DpRelease> detail(@PathVariable Long id) {
        return DpApiResponse.success(releaseService.detail(id));
    }

    @PostMapping
    public DpApiResponse<DpRelease> create(@RequestBody DpReleaseRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.create(request), "发布物已构建");
    }

    @PostMapping("/{id}/publish")
    public DpApiResponse<DpRelease> publish(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.publish(id), "发布物已发布");
    }

    @PostMapping("/{id}/deprecate")
    public DpApiResponse<DpRelease> deprecate(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.deprecate(id), "发布物已废弃");
    }

    @GetMapping("/{id}/items")
    public DpApiResponse<DpPageResult<DpReleaseItemView>> items(
            @PathVariable Long id,
            @RequestParam(required = false) String split,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(releaseService.items(id, split, pageNum, pageSize));
    }

    @GetMapping("/{id}/exports")
    public DpApiResponse<List<DpExportJob>> exports(@PathVariable Long id) {
        return DpApiResponse.success(releaseService.exports(id));
    }

    @PostMapping("/{id}/export")
    public DpApiResponse<DpExportJob> export(@PathVariable Long id,
                                             @RequestParam(required = false) String format) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.export(id, format), "导出完成");
    }

    @PostMapping("/{id}/generate-artifacts")
    public DpApiResponse<List<avicit.form.dataproduct.release.domain.DpArtifact>> generateArtifacts(
            @PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.generateReleaseArtifacts(id), "发布物制品已生成");
    }
}
