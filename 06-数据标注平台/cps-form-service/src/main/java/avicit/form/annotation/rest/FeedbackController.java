package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.FeedbackRequest;
import avicit.form.annotation.dto.FeedbackToTaskRequest;
import avicit.form.annotation.entity.AnFeedback;
import avicit.form.annotation.service.FeedbackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 反馈接口：消费方提交，管理端分诊。 */
@RestController
@RequestMapping("/api/form/annotation/feedback")
public class FeedbackController {

    @Autowired
    private FeedbackService feedbackService;

    @PostMapping
    public ApiResponse<AnFeedback> create(@RequestBody FeedbackRequest request) {
        return ApiResponse.success(feedbackService.create(request), "反馈已提交");
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<AnFeedback>> page(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long releaseId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(feedbackService.page(status, releaseId, keyword, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<AnFeedback> detail(@PathVariable Long id) {
        return ApiResponse.success(feedbackService.detail(id));
    }

    @PostMapping("/{id}/triage")
    public ApiResponse<AnFeedback> triage(@PathVariable Long id,
                                          @RequestBody Map<String, String> body) {
        RequestContext.requireAdmin();
        String status = body == null ? null : body.get("status");
        return ApiResponse.success(feedbackService.triage(id, status), "状态已更新");
    }

    @PostMapping("/{id}/to-task")
    public ApiResponse<Map<String, Object>> toTask(@PathVariable Long id,
                                                   @RequestBody(required = false) FeedbackToTaskRequest request) {
        RequestContext.requireAdmin();
        return ApiResponse.success(feedbackService.toTask(id, request), "补标任务已创建");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> delete(@PathVariable Long id) {
        RequestContext.requireAdmin();
        feedbackService.delete(id);
        return ApiResponse.success("反馈已删除");
    }
}
