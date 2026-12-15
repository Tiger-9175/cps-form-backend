package avicit.form.dataproduct.work.api;

import avicit.form.dataproduct.common.api.DpApiResponse;
import avicit.form.dataproduct.common.api.DpPageResult;
import avicit.form.dataproduct.common.context.DpRequestContext;
import avicit.form.dataproduct.work.application.DpTaskService;
import avicit.form.dataproduct.work.domain.DpTask;
import avicit.form.dataproduct.work.dto.DpTaskRequest;
import avicit.form.dataproduct.work.dto.DpWorkItemView;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 任务接口。 */
@RestController
@RequestMapping("/api/form/dp/tasks")
public class DpTaskController {

    @Autowired
    private DpTaskService taskService;

    @GetMapping
    public DpApiResponse<DpPageResult<DpTask>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(
                taskService.page(keyword, status, dataType, taskType, pageNum, pageSize));
    }

    @GetMapping("/type-summary")
    public DpApiResponse<java.util.List<java.util.Map<String, Object>>> typeSummary(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String dataType) {
        return DpApiResponse.success(taskService.typeSummary(keyword, status, dataType));
    }

    @GetMapping("/{id}")
    public DpApiResponse<DpTask> detail(@PathVariable Long id) {
        return DpApiResponse.success(taskService.detail(id));
    }

    @PostMapping
    public DpApiResponse<DpTask> create(@RequestBody DpTaskRequest request) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(taskService.create(request), "任务已创建");
    }

    @PostMapping("/{id}/publish")
    public DpApiResponse<DpTask> publish(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(taskService.publish(id), "任务已发布并生成工作项");
    }

    @PostMapping("/{id}/close")
    public DpApiResponse<DpTask> close(@PathVariable Long id) {
        DpRequestContext.requireAdmin();
        return DpApiResponse.success(taskService.close(id), "任务已关闭");
    }

    @GetMapping("/{id}/work-items")
    public DpApiResponse<DpPageResult<DpWorkItemView>> workItems(
            @PathVariable Long id,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize) {
        return DpApiResponse.success(taskService.workItems(id, status, pageNum, pageSize));
    }
}
