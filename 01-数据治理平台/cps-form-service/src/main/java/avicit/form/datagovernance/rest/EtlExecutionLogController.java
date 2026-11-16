package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.EtlExecutionLog;
import avicit.form.datagovernance.service.IEtlExecutionLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/etl-execution-log")
public class EtlExecutionLogController extends BaseController<IEtlExecutionLogService, EtlExecutionLog> {
    @Autowired
    private IEtlExecutionLogService etlExecutionLogService;

    @Autowired
    public void configure() { setService(this.etlExecutionLogService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<EtlExecutionLog>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<EtlExecutionLog>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<EtlExecutionLog> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody EtlExecutionLog entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody EtlExecutionLog entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
