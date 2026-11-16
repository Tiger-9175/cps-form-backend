package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.SensitiveDiscoveryResult;
import avicit.form.datagovernance.service.ISensitiveDiscoveryResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/form/sensitive-discovery-result")
public class SensitiveDiscoveryResultController extends BaseController<ISensitiveDiscoveryResultService, SensitiveDiscoveryResult> {

    @Autowired
    private ISensitiveDiscoveryResultService sensitiveDiscoveryResultService;

    @Autowired
    public void configure() {
        setService(this.sensitiveDiscoveryResultService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<SensitiveDiscoveryResult>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<SensitiveDiscoveryResult>> list() {
        return doList();
    }

    /**
     * 按发现任务 ID 查询结果（前端 /sensitive-discovery-result/by-task/{taskId}）
     */
    @GetMapping("/by-task/{taskId}")
    public ApiResponse<PageResult<SensitiveDiscoveryResult>> pageByTaskId(
            @PathVariable Long taskId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return successPage(service.pageByTaskId(taskId, pageNum, pageSize));
    }

    /**
     * 按敏感类型分组统计（前端 /sensitive-discovery-result/stats，返回 { total, byType }）
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getStats() {
        return ApiResponse.success(service.getStats());
    }

    @GetMapping("/{id}")
    public ApiResponse<SensitiveDiscoveryResult> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody SensitiveDiscoveryResult entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody SensitiveDiscoveryResult entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
