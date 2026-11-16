package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.SensitiveDiscoveryTask;
import avicit.form.datagovernance.service.ISensitiveDiscoveryTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/sensitive-discovery-task")
public class SensitiveDiscoveryTaskController extends BaseController<ISensitiveDiscoveryTaskService, SensitiveDiscoveryTask> {

    @Autowired
    private ISensitiveDiscoveryTaskService sensitiveDiscoveryTaskService;

    @Autowired
    public void configure() {
        setService(this.sensitiveDiscoveryTaskService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<SensitiveDiscoveryTask>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<SensitiveDiscoveryTask>> list() {
        return doList();
    }

    // 注：以下两个端点定义在 @GetMapping("/{id}") 之前，避免路径匹配产生歧义。

    /**
     * 启动发现任务（前端 POST /sensitive-discovery-task/{id}/start）
     */
    @PostMapping("/{id}/start")
    public ApiResponse<SensitiveDiscoveryTask> start(@PathVariable Long id) {
        SensitiveDiscoveryTask updated = sensitiveDiscoveryTaskService.startTask(id);
        if (updated == null) {
            return ApiResponse.error("任务不存在: " + id);
        }
        return ApiResponse.success(updated);
    }

    /**
     * 停止发现任务（前端 POST /sensitive-discovery-task/{id}/stop）
     */
    @PostMapping("/{id}/stop")
    public ApiResponse<SensitiveDiscoveryTask> stop(@PathVariable Long id) {
        SensitiveDiscoveryTask updated = sensitiveDiscoveryTaskService.stopTask(id);
        if (updated == null) {
            return ApiResponse.error("任务不存在: " + id);
        }
        return ApiResponse.success(updated);
    }

    @GetMapping("/{id}")
    public ApiResponse<SensitiveDiscoveryTask> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody SensitiveDiscoveryTask entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody SensitiveDiscoveryTask entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
