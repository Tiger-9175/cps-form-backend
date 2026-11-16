package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ProfilingTask;
import avicit.form.datagovernance.service.IProfilingTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/form/profiling-task")
public class ProfilingTaskController extends BaseController<IProfilingTaskService, ProfilingTask> {
    @Autowired
    private IProfilingTaskService profilingTaskService;

    @Autowired
    public void configure() { setService(this.profilingTaskService); }

    /**
     * 执行真实画像分析（P1 建设，2026-08-31）
     *
     * <p>GET /api/form/profiling-task/run?tableName=xxx&amp;tablespace=xxx
     * 基于 Oracle 真实数据执行列级统计并写入任务与列结果。
     * 返回 {task: {...}, columns: [...]}。</p>
     *
     * <p>注意：/run 为精确路径，优先于 /{id} 匹配。</p>
     */
    @GetMapping("/run")
    public ApiResponse<Map<String, Object>> run(
            @RequestParam String tableName,
            @RequestParam(required = false) String tablespace) {
        return ApiResponse.success(profilingTaskService.runProfiling(tableName, tablespace));
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<ProfilingTask>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<ProfilingTask>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<ProfilingTask> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody ProfilingTask entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody ProfilingTask entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
