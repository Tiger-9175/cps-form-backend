package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.RowAccessPolicy;
import avicit.form.datagovernance.service.IRowAccessPolicyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/row-access-policy")
public class RowAccessPolicyController extends BaseController<IRowAccessPolicyService, RowAccessPolicy> {

    @Autowired
    private IRowAccessPolicyService rowAccessPolicyService;

    @Autowired
    public void configure() {
        setService(this.rowAccessPolicyService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<RowAccessPolicy>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<RowAccessPolicy>> list() {
        return doList();
    }

    @GetMapping("/{id}")
    public ApiResponse<RowAccessPolicy> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody RowAccessPolicy entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody RowAccessPolicy entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
