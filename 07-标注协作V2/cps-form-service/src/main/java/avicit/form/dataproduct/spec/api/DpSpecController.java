package avicit.form.dataproduct.spec.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.spec.application.DpSpecService;
import avicit.form.dataproduct.spec.domain.DpGuideline;
import avicit.form.dataproduct.spec.domain.DpLabel;
import avicit.form.dataproduct.spec.domain.DpLabelSet;
import avicit.form.dataproduct.spec.domain.DpTemplate;
import avicit.form.dataproduct.spec.dto.DpGuidelineRequest;
import avicit.form.dataproduct.spec.dto.DpLabelRequest;
import avicit.form.dataproduct.spec.dto.DpLabelSetRequest;
import avicit.form.dataproduct.spec.dto.DpTemplateRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 模板 / 标签集 / 规范接口。 */
@RestController
public class DpSpecController {

    @Autowired
    private DpSpecService specService;

    // ------------------------- 标签集 -------------------------

    @GetMapping("/api/form/dp/label-sets")
    public DpApiResponse<DpPageResult<DpLabelSet>> labelSetPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(specService.labelSetPage(keyword, dataType, status, pageNum, pageSize));
    }

    @GetMapping("/api/form/dp/label-sets/{id}")
    public DpApiResponse<Map<String, Object>> labelSetDetail(@PathVariable Long id) {
        return DpApiResponse.success(specService.labelSetDetail(id));
    }

    @PostMapping("/api/form/dp/label-sets")
    public DpApiResponse<DpLabelSet> createLabelSet(@RequestBody DpLabelSetRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.createLabelSet(request), "标签集已创建");
    }

    @PutMapping("/api/form/dp/label-sets/{id}")
    public DpApiResponse<?> updateLabelSet(@PathVariable Long id, @RequestBody DpLabelSetRequest request) {
        DpRequestContext.requireAdmin();
        specService.updateLabelSet(id, request);
        return DpApiResponse.success(null, "标签集已更新");
    }

    @PostMapping("/api/form/dp/label-sets/{id}/publish")
    public DpApiResponse<DpLabelSet> publishLabelSet(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.publishLabelSet(id), "标签集已发布");
    }

    @PostMapping("/api/form/dp/label-sets/{id}/offline")
    public DpApiResponse<DpLabelSet> offlineLabelSet(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.offlineLabelSet(id), "标签集已下线");
    }

    @GetMapping("/api/form/dp/label-sets/{id}/labels")
    public DpApiResponse<List<DpLabel>> labels(@PathVariable Long id) {
        return DpApiResponse.success(specService.labels(id));
    }

    @PostMapping("/api/form/dp/label-sets/{id}/labels")
    public DpApiResponse<DpLabel> addLabel(@PathVariable Long id, @RequestBody DpLabelRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.addLabel(id, request), "标签已新增");
    }

    @PutMapping("/api/form/dp/labels/{labelId}")
    public DpApiResponse<?> updateLabel(@PathVariable Long labelId, @RequestBody DpLabelRequest request) {
        DpRequestContext.requireAdmin();
        specService.updateLabel(labelId, request);
        return DpApiResponse.success(null, "标签已更新");
    }

    @DeleteMapping("/api/form/dp/labels/{labelId}")
    public DpApiResponse<?> deleteLabel(@PathVariable Long labelId) {
        DpRequestContext.requireAdmin();
        specService.deleteLabel(labelId);
        return DpApiResponse.success(null, "标签已删除");
    }

    // ------------------------- 模板 -------------------------

    @GetMapping("/api/form/dp/templates")
    public DpApiResponse<DpPageResult<DpTemplate>> templatePage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(specService.templatePage(keyword, dataType, taskType, status,
                pageNum, pageSize));
    }

    @GetMapping("/api/form/dp/templates/{id}")
    public DpApiResponse<Map<String, Object>> templateDetail(@PathVariable Long id) {
        return DpApiResponse.success(specService.templateDetail(id));
    }

    @PostMapping("/api/form/dp/templates")
    public DpApiResponse<DpTemplate> createTemplate(@RequestBody DpTemplateRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.createTemplate(request), "模板已创建");
    }

    @PutMapping("/api/form/dp/templates/{id}")
    public DpApiResponse<?> updateTemplate(@PathVariable Long id, @RequestBody DpTemplateRequest request) {
        DpRequestContext.requireAdmin();
        specService.updateTemplate(id, request);
        return DpApiResponse.success(null, "模板已更新");
    }

    @PostMapping("/api/form/dp/templates/{id}/publish")
    public DpApiResponse<DpTemplate> publishTemplate(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.publishTemplate(id), "模板已发布");
    }

    @PostMapping("/api/form/dp/templates/{id}/offline")
    public DpApiResponse<DpTemplate> offlineTemplate(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.offlineTemplate(id), "模板已下线");
    }

    // ------------------------- 规范 -------------------------

    @GetMapping("/api/form/dp/templates/{id}/guidelines")
    public DpApiResponse<List<DpGuideline>> guidelines(@PathVariable Long id) {
        return DpApiResponse.success(specService.guidelines(id));
    }

    @PostMapping("/api/form/dp/templates/{id}/guidelines")
    public DpApiResponse<DpGuideline> createGuideline(@PathVariable Long id,
                                                      @RequestBody DpGuidelineRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.createGuideline(id, request), "规范已创建");
    }

    @PutMapping("/api/form/dp/guidelines/{id}")
    public DpApiResponse<?> updateGuideline(@PathVariable Long id,
                                            @RequestBody DpGuidelineRequest request) {
        DpRequestContext.requireAdmin();
        specService.updateGuideline(id, request);
        return DpApiResponse.success(null, "规范已更新");
    }

    @PostMapping("/api/form/dp/guidelines/{id}/publish")
    public DpApiResponse<DpGuideline> publishGuideline(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.publishGuideline(id), "规范已发布");
    }

    @PostMapping("/api/form/dp/guidelines/{id}/offline")
    public DpApiResponse<DpGuideline> offlineGuideline(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(specService.offlineGuideline(id), "规范已下线");
    }
}
