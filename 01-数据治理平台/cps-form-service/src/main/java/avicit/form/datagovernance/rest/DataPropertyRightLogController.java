package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DataPropertyRightLog;
import avicit.form.datagovernance.service.IDataPropertyRightLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/data-property-right-log")
public class DataPropertyRightLogController extends BaseController<IDataPropertyRightLogService, DataPropertyRightLog> {
    @Autowired
    private IDataPropertyRightLogService dataPropertyRightLogService;

    @Autowired
    public void configure() { setService(this.dataPropertyRightLogService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<DataPropertyRightLog>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<DataPropertyRightLog>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<DataPropertyRightLog> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody DataPropertyRightLog entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody DataPropertyRightLog entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
