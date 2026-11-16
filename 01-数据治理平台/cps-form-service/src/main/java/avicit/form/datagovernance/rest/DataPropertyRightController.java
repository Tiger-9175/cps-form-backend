package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DataPropertyRight;
import avicit.form.datagovernance.service.IDataPropertyRightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/data-property-right")
public class DataPropertyRightController extends BaseController<IDataPropertyRightService, DataPropertyRight> {
    @Autowired
    private IDataPropertyRightService dataPropertyRightService;

    @Autowired
    public void configure() { setService(this.dataPropertyRightService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<DataPropertyRight>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<DataPropertyRight>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<DataPropertyRight> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody DataPropertyRight entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody DataPropertyRight entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
