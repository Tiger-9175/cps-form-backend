package avicit.form.dataproduct.work.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.work.application.DpWorkService;
import avicit.form.dataproduct.work.domain.DpSubmission;
import avicit.form.dataproduct.work.dto.DpQcRequest;
import avicit.form.dataproduct.work.dto.DpWorkItemRequest;
import avicit.form.dataproduct.work.dto.DpWorkItemView;
import avicit.form.dataproduct.work.dto.DpWorkbenchSchema;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 工作项 / 提交 / 质检接口。 */
@RestController
public class DpWorkController {

    @Autowired
    private DpWorkService workService;

    @GetMapping("/api/form/dp/work-items/pool")
    public DpApiResponse<DpPageResult<DpWorkItemView>> pool(
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(workService.pool(taskId, taskType, keyword, pageNum, pageSize));
    }

    @GetMapping("/api/form/dp/work-items/pool/summary")
    public DpApiResponse<List<Map<String, Object>>> poolSummary(
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) String keyword) {
        return DpApiResponse.success(workService.poolSummary(taskId, keyword));
    }

    @GetMapping("/api/form/dp/work-items/mine")
    public DpApiResponse<DpPageResult<DpWorkItemView>> mine(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(workService.mine(status, taskType, pageNum, pageSize));
    }

    @GetMapping("/api/form/dp/work-items/mine/summary")
    public DpApiResponse<List<Map<String, Object>>> mineSummary(
            @RequestParam(required = false) String status) {
        return DpApiResponse.success(workService.mineSummary(status));
    }

    @PostMapping("/api/form/dp/work-items/{id}/claim")
    public DpApiResponse<DpWorkItemView> claim(@PathVariable Long id) {
        return DpApiResponse.success(workService.claim(id), "已领取");
    }

    @PutMapping("/api/form/dp/work-items/{id}/draft")
    public DpApiResponse<DpWorkItemView> saveDraft(@PathVariable Long id,
                                                   @RequestBody(required = false) DpWorkItemRequest request) {
        return DpApiResponse.success(
                workService.saveDraft(id, request == null ? null : request.getDraftJson()), "草稿已保存");
    }

    @PostMapping("/api/form/dp/work-items/{id}/submit")
    public DpApiResponse<DpSubmission> submit(@PathVariable Long id,
                                              @RequestBody DpWorkItemRequest request) {
        String resultJson = request == null ? null : request.getResultJson();
        return DpApiResponse.success(workService.submit(id, resultJson), "已提交");
    }

    @GetMapping("/api/form/dp/work-items/{id}/submissions")
    public DpApiResponse<List<DpSubmission>> submissions(@PathVariable Long id) {
        return DpApiResponse.success(workService.submissions(id));
    }

    @GetMapping("/api/form/dp/work-items/{id}/events")
    public DpApiResponse<List<Map<String, Object>>> events(@PathVariable Long id) {
        return DpApiResponse.success(workService.events(id));
    }

    @GetMapping("/api/form/dp/work-items/{id}/schema")
    public DpApiResponse<DpWorkbenchSchema> schema(@PathVariable Long id) {
        return DpApiResponse.success(workService.schema(id));
    }

    @GetMapping("/api/form/dp/work-items/{id}/peers")
    public DpApiResponse<List<Map<String, Object>>> peers(@PathVariable Long id) {
        return DpApiResponse.success(workService.peers(id));
    }

    @PostMapping("/api/form/dp/qc/work-items/{id}/arbitrate")
    public DpApiResponse<DpWorkItemView> arbitrate(@PathVariable Long id,
                                                   @RequestBody Map<String, Object> request) {
        DpRequestContext.requireAdmin();
        Long submissionId = request.get("submissionId") == null ? null
                : Long.valueOf(String.valueOf(request.get("submissionId")));
        String remark = request.get("remark") == null ? null : String.valueOf(request.get("remark"));
        return DpApiResponse.success(workService.arbitrate(id, submissionId, remark), "仲裁完成");
    }

    @GetMapping("/api/form/dp/qc/pending")
    public DpApiResponse<DpPageResult<DpWorkItemView>> qcPending(
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(workService.qcPending(taskId, taskType, pageNum, pageSize));
    }

    @GetMapping("/api/form/dp/qc/pending/summary")
    public DpApiResponse<List<Map<String, Object>>> qcPendingSummary(
            @RequestParam(required = false) Long taskId) {
        return DpApiResponse.success(workService.qcPendingSummary(taskId));
    }

    @PostMapping("/api/form/dp/qc/work-items/{id}/review")
    public DpApiResponse<DpWorkItemView> review(@PathVariable Long id,
                                                @RequestBody DpQcRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(workService.review(id, request), "质检已完成");
    }

    @PostMapping("/api/form/dp/qc/work-items/{id}/accept")
    public DpApiResponse<DpWorkItemView> accept(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(workService.accept(id), "已验收");
    }
}
