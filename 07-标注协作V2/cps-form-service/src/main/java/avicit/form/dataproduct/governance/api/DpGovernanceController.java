package avicit.form.dataproduct.governance.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.governance.application.DpFeedbackService;
import avicit.form.dataproduct.governance.domain.DpFeedback;
import avicit.form.dataproduct.governance.domain.DpFeedbackCluster;
import avicit.form.dataproduct.governance.dto.DpFeedbackRequest;
import avicit.form.dataproduct.governance.dto.DpFeedbackTriageRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 反馈 / 聚类 / 血缘 / 审计接口。 */
@RestController
@RequestMapping("/api/form/dp")
public class DpGovernanceController {

    @Autowired
    private DpFeedbackService feedbackService;

    @GetMapping("/feedback")
    public DpApiResponse<DpPageResult<DpFeedback>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sourceType,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(feedbackService.page(keyword, status, sourceType, severity,
                pageNum, pageSize));
    }

    @GetMapping("/feedback/{id}")
    public DpApiResponse<DpFeedback> detail(@PathVariable Long id) {
        return DpApiResponse.success(feedbackService.detail(id));
    }

    @PostMapping("/feedback")
    public DpApiResponse<DpFeedback> create(@RequestBody DpFeedbackRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(feedbackService.create(request), "反馈已登记");
    }

    @PutMapping("/feedback/{id}")
    public DpApiResponse<?> update(@PathVariable Long id, @RequestBody DpFeedbackRequest request) {
        DpRequestContext.requireAdmin();
        feedbackService.update(id, request);
        return DpApiResponse.success(null, "反馈已更新");
    }

    @PostMapping("/feedback/{id}/triage")
    public DpApiResponse<DpFeedback> triage(@PathVariable Long id,
                                            @RequestBody DpFeedbackTriageRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(feedbackService.triage(id, request), "反馈已分诊");
    }

    @PostMapping("/feedback/{id}/fix")
    public DpApiResponse<DpFeedback> fix(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(feedbackService.fix(id), "反馈已标记修复");
    }

    @PostMapping("/feedback/{id}/close")
    public DpApiResponse<DpFeedback> close(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(feedbackService.close(id), "反馈已关闭");
    }

    @GetMapping("/feedback/clusters")
    public DpApiResponse<List<DpFeedbackCluster>> clusters() {
        return DpApiResponse.success(feedbackService.clusters());
    }

    @PostMapping("/feedback/clusters")
    public DpApiResponse<DpFeedbackCluster> createCluster(@RequestBody Map<String, String> request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(
                feedbackService.createCluster(request.get("title"), request.get("rootCause")), "聚类已创建");
    }

    @GetMapping("/lineage")
    public DpApiResponse<DpPageResult<Map<String, Object>>> lineage(
            @RequestParam(required = false) String srcType,
            @RequestParam(required = false) String srcId,
            @RequestParam(required = false) String dstType,
            @RequestParam(required = false) String dstId,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(feedbackService.lineage(srcType, srcId, dstType, dstId,
                pageNum, pageSize));
    }

    @GetMapping("/audit")
    public DpApiResponse<DpPageResult<Map<String, Object>>> audit(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(feedbackService.auditPage(module, action, pageNum, pageSize));
    }
}
