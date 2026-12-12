package avicit.form.annotation.rest;

import avicit.form.annotation.common.ApiResponse;
import avicit.form.annotation.common.PageResult;
import avicit.form.annotation.common.RequestContext;
import avicit.form.annotation.dto.TaskRequest;
import avicit.form.annotation.entity.AnTask;
import avicit.form.annotation.entity.AnTaskItem;
import avicit.form.annotation.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 任务接口：任务广场、发布、领取、监控、验收。 */
@RestController
@RequestMapping("/api/form/annotation/task")
public class TaskController {

    @Autowired
    private TaskService taskService;

    /** 任务广场（业务端） */
    @GetMapping("/market")
    public ApiResponse<PageResult<AnTask>> market(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(taskService.market(keyword, dataType, pageNum, pageSize));
    }

    /** 任务管理（管理端） */
    @GetMapping("/page")
    public ApiResponse<PageResult<AnTask>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "false") boolean mine,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        RequestContext.requireAdmin();
        return ApiResponse.page(taskService.page(keyword, status, mine, pageNum, pageSize));
    }

    /** 我的任务（业务端） */
    @GetMapping("/my")
    public ApiResponse<List<Map<String, Object>>> myTasks() {
        return ApiResponse.success(taskService.myTasks());
    }

    @GetMapping("/{id}")
    public ApiResponse<AnTask> detail(@PathVariable Long id) {
        return ApiResponse.success(taskService.detail(id));
    }

    @PostMapping
    public ApiResponse<AnTask> create(@RequestBody TaskRequest request) {
        return ApiResponse.success(taskService.create(request), "任务已创建（草稿）");
    }

    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody TaskRequest request) {
        taskService.update(id, request);
        return ApiResponse.success("任务已更新");
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<?> publish(@PathVariable Long id) {
        taskService.publish(id);
        return ApiResponse.success("任务已发布，标注员可领取");
    }

    @PostMapping("/{id}/close")
    public ApiResponse<?> close(@PathVariable Long id) {
        taskService.close(id);
        return ApiResponse.success("任务已关闭");
    }

    @GetMapping("/workload")
    public ApiResponse<List<avicit.form.annotation.dto.WorkloadItem>> workload(
            @RequestParam(required = false) String assigneeId) {
        RequestContext.requireAdmin();
        return ApiResponse.success(taskService.workload(assigneeId));
    }

    @PostMapping("/{id}/assign")
    public ApiResponse<Map<String, Object>> assign(@PathVariable Long id,
                                                   @RequestBody Map<String, Object> body) {
        RequestContext.requireAdmin();
        Object uid = body == null ? null : body.get("userId");
        if (uid == null) {
            throw new avicit.form.annotation.common.BizException("请指定标注员");
        }
        Object uname = body.get("userName");
        Integer count = 1;
        Object c = body.get("count");
        if (c != null) {
            try {
                count = Integer.valueOf(String.valueOf(c));
            } catch (NumberFormatException ignore) {
                count = 1;
            }
        }
        return ApiResponse.success(taskService.assign(id, String.valueOf(uid),
                uname == null ? null : String.valueOf(uname), count), "指派成功");
    }

    @PostMapping("/{id}/claim")
    public ApiResponse<Map<String, Object>> claim(@PathVariable Long id,
                                                  @RequestBody(required = false) Map<String, Object> body) {
        Integer count = 1;
        if (body != null && body.get("count") != null) {
            try {
                count = Integer.valueOf(String.valueOf(body.get("count")));
            } catch (NumberFormatException ignore) {
                count = 1;
            }
        }
        return ApiResponse.success(taskService.claim(id, count), "领取成功");
    }

    @GetMapping("/{id}/items")
    public ApiResponse<PageResult<AnTaskItem>> items(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String assigneeId,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        RequestContext.requireAdmin();
        return ApiResponse.page(taskService.items(id, status, assigneeId, pageNum, pageSize));
    }

    @PostMapping("/{id}/accept")
    public ApiResponse<Map<String, Object>> accept(@PathVariable Long id) {
        return ApiResponse.success(taskService.accept(id), "验收完成，积分已发放");
    }
}
