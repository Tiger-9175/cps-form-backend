package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.EtlExecutionLog;
import avicit.form.datagovernance.entity.EtlPipeline;
import avicit.form.datagovernance.service.IEtlPipelineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/etl-pipeline")
public class EtlPipelineController extends BaseController<IEtlPipelineService, EtlPipeline> {
    @Autowired
    private IEtlPipelineService etlPipelineService;

    @Autowired
    public void configure() { setService(this.etlPipelineService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<EtlPipeline>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<EtlPipeline>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<EtlPipeline> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody EtlPipeline entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody EtlPipeline entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }

    @PostMapping("/{id}/start")
    public ApiResponse<?> start(@PathVariable Long id) {
        java.util.Map<String, Object> r = etlPipelineService.start(id);
        return ApiResponse.of((Boolean) r.get("success"), r, (String) r.get("message"));
    }

    @PostMapping("/{id}/stop")
    public ApiResponse<?> stop(@PathVariable Long id) {
        java.util.Map<String, Object> r = etlPipelineService.stop(id);
        return ApiResponse.of((Boolean) r.get("success"), r, (String) r.get("message"));
    }

    @PostMapping("/{id}/execute")
    public ApiResponse<?> execute(@PathVariable Long id) {
        java.util.Map<String, Object> r = etlPipelineService.execute(id);
        return ApiResponse.of((Boolean) r.get("success"), r, (String) r.get("message"));
    }

    @GetMapping("/{pipelineId}/logs")
    public ApiResponse<java.util.List<EtlExecutionLog>> logs(@PathVariable Long pipelineId) {
        return success(etlPipelineService.getLogs(pipelineId));
    }
}
