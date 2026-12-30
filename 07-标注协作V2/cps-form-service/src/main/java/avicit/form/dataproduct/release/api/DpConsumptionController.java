package avicit.form.dataproduct.release.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.release.application.DpReleaseService;
import avicit.form.dataproduct.release.domain.DpEvalRun;
import avicit.form.dataproduct.release.domain.DpEvalSet;
import avicit.form.dataproduct.release.domain.DpEvalTarget;
import avicit.form.dataproduct.release.domain.DpKbPackage;
import avicit.form.dataproduct.release.domain.DpTrainingPackage;
import avicit.form.dataproduct.release.dto.DpEvalRunRequest;
import avicit.form.dataproduct.release.dto.DpEvalSetRequest;
import avicit.form.dataproduct.release.dto.DpPackageRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 评测集 / 知识包 / 训练包接口。 */
@RestController
public class DpConsumptionController {

    @Autowired
    private DpReleaseService releaseService;

    @GetMapping("/api/form/dp/eval-sets")
    public DpApiResponse<DpPageResult<DpEvalSet>> evalPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String evalType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(releaseService.evalPage(keyword, evalType, status, pageNum, pageSize));
    }

    @GetMapping("/api/form/dp/eval-sets/{id}")
    public DpApiResponse<Map<String, Object>> evalDetail(@PathVariable Long id) {
        return DpApiResponse.success(releaseService.evalDetail(id));
    }

    @PostMapping("/api/form/dp/eval-sets")
    public DpApiResponse<DpEvalSet> createEvalSet(@RequestBody DpEvalSetRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.createEvalSet(request), "评测集已生成");
    }

    @PostMapping("/api/form/dp/eval-sets/{id}/publish")
    public DpApiResponse<DpEvalSet> publishEvalSet(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.publishEvalSet(id), "评测集已发布");
    }

    @PostMapping("/api/form/dp/eval-sets/{id}/generate")
    public DpApiResponse<DpEvalSet> generateEvalSet(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.generateEvalSet(id), "评测集文件已生成");
    }

    @GetMapping("/api/form/dp/eval-targets")
    public DpApiResponse<List<DpEvalTarget>> targets() {
        return DpApiResponse.success(releaseService.targets());
    }

    @PostMapping("/api/form/dp/eval-targets")
    public DpApiResponse<DpEvalTarget> createTarget(@RequestBody DpEvalTarget target) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.createTarget(target), "评测目标已创建");
    }

    @PostMapping("/api/form/dp/eval-sets/{id}/runs")
    public DpApiResponse<DpEvalRun> createRun(@PathVariable Long id,
                                              @RequestBody(required = false) DpEvalRunRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.createRun(id, request), "评测已完成");
    }

    @GetMapping("/api/form/dp/eval-sets/{id}/runs")
    public DpApiResponse<List<DpEvalRun>> runs(@PathVariable Long id) {
        return DpApiResponse.success(releaseService.runs(id));
    }

    @GetMapping("/api/form/dp/eval-runs/{id}/results")
    public DpApiResponse<List<Map<String, Object>>> runResults(@PathVariable Long id) {
        return DpApiResponse.success(releaseService.runResults(id));
    }

    @PostMapping("/api/form/dp/eval-runs/{id}/export")
    public DpApiResponse<List<avicit.form.dataproduct.release.domain.DpArtifact>> exportRunReport(
            @PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.exportEvalRun(id), "评测报告已生成");
    }

    @GetMapping("/api/form/dp/packages/kb")
    public DpApiResponse<DpPageResult<DpKbPackage>> kbPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(releaseService.kbPage(keyword, pageNum, pageSize));
    }

    @PostMapping("/api/form/dp/packages/kb")
    public DpApiResponse<DpKbPackage> createKb(@RequestBody DpPackageRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.createKbPackage(request), "知识包已生成");
    }

    @PostMapping("/api/form/dp/packages/kb/{id}/generate")
    public DpApiResponse<DpKbPackage> generateKb(@PathVariable Long id,
                                                 @RequestBody(required = false) DpPackageRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.generateKbPackage(id, request), "知识包制品已生成");
    }

    @PostMapping("/api/form/dp/packages/kb/{id}/sync")
    public DpApiResponse<Map<String, Object>> syncKb(@PathVariable Long id,
                                                     @RequestBody(required = false) Map<String, String> request) {
        DpRequestContext.requireAdmin();
        String targetType = request == null ? null : request.get("targetType");
        String targetRef = request == null ? null : request.get("targetRef");
        return DpApiResponse.success(releaseService.syncKb(id, targetType, targetRef), "同步任务已登记");
    }

    @GetMapping("/api/form/dp/packages/kb/{id}/syncs")
    public DpApiResponse<List<Map<String, Object>>> kbSyncs(@PathVariable Long id) {
        return DpApiResponse.success(releaseService.kbSyncs(id));
    }

    @GetMapping("/api/form/dp/packages/training")
    public DpApiResponse<DpPageResult<DpTrainingPackage>> trainingPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(releaseService.trainingPage(keyword, pageNum, pageSize));
    }

    @PostMapping("/api/form/dp/packages/training")
    public DpApiResponse<DpTrainingPackage> createTraining(@RequestBody DpPackageRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.createTrainingPackage(request), "训练包已生成");
    }

    @PostMapping("/api/form/dp/packages/training/{id}/generate")
    public DpApiResponse<DpTrainingPackage> generateTraining(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(releaseService.generateTrainingPackage(id), "训练包制品已生成");
    }
}
