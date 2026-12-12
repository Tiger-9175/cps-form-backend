package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.BizException;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.entity.AnDatasetRelease;
import avicit.form.annotation.entity.AnExportJob;
import avicit.form.annotation.service.ExportService;
import avicit.form.annotation.service.ReleaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/** 数据资产目录：面向模型/RAG 消费方，只读已发布版本。 */
@RestController("anCatalogController")
@RequestMapping("/api/form/annotation/catalog")
public class CatalogController {

    @Autowired
    private ReleaseService releaseService;

    @Autowired
    private ExportService exportService;

    @GetMapping("/page")
    public ApiResponse<PageResult<AnDatasetRelease>> page(
            @RequestParam(required = false) String releaseType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(releaseService.page(releaseType, "RELEASED", keyword, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        AnDatasetRelease release = releaseService.detail(id);
        if (!"RELEASED".equals(release.getStatus()) && !"DEPRECATED".equals(release.getStatus())) {
            throw new BizException("该版本尚未发布，不能从资产目录访问");
        }
        PageResult<AnExportJob> exports = exportService.page(id, 1, 100);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("release", release);
        result.put("exports", exports.getItems());
        return ApiResponse.success(result);
    }
}
