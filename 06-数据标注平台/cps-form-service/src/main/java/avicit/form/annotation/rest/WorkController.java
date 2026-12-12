package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.WorkPayload;
import avicit.form.annotation.entity.AnTaskItem;
import avicit.form.annotation.service.WorkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/** 标注工作台接口。 */
@RestController
@RequestMapping("/api/form/annotation/work")
public class WorkController {

    @Autowired
    private WorkService workService;

    /** 继续标注：返回最近一个待处理任务包，全部完成时 data 为 null */
    @GetMapping("/next")
    public ApiResponse<AnTaskItem> next() {
        return ApiResponse.success(workService.next());
    }

    @GetMapping("/item/{itemId}")
    public ApiResponse<AnTaskItem> detail(@PathVariable Long itemId) {
        return ApiResponse.success(workService.detail(itemId));
    }

    @PostMapping("/item/{itemId}/draft")
    public ApiResponse<?> saveDraft(@PathVariable Long itemId, @RequestBody WorkPayload payload) {
        workService.saveDraft(itemId, payload.getDraftJson());
        return ApiResponse.success("草稿已保存");
    }

    @PostMapping("/item/{itemId}/prefill")
    public ApiResponse<?> prefill(@PathVariable Long itemId, @RequestBody WorkPayload payload) {
        RequestContext.requireAdmin();
        workService.prefill(itemId, payload.getDraftJson());
        return ApiResponse.success("预填已写入草稿");
    }

    @PostMapping("/item/{itemId}/submit")
    public ApiResponse<AnTaskItem> submit(@PathVariable Long itemId, @RequestBody WorkPayload payload) {
        return ApiResponse.success(workService.submit(itemId, payload.getResultJson()), "提交成功，等待质检");
    }

    @GetMapping("/my-items")
    public ApiResponse<PageResult<AnTaskItem>> myItems(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String statusGroup,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(workService.myItems(status, statusGroup, pageNum, pageSize));
    }
}
