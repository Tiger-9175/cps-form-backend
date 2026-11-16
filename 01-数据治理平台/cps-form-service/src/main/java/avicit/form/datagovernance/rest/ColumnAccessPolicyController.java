package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ColumnAccessPolicy;
import avicit.form.datagovernance.service.IColumnAccessPolicyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/form/column-access-policy")
public class ColumnAccessPolicyController extends BaseController<IColumnAccessPolicyService, ColumnAccessPolicy> {

    @Autowired
    private IColumnAccessPolicyService columnAccessPolicyService;

    @Autowired
    public void configure() {
        setService(this.columnAccessPolicyService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<ColumnAccessPolicy>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<ColumnAccessPolicy>> list() {
        return doList();
    }

    /**
     * 按表名查询列级访问策略（前端 /column-access-policy/by-table）
     */
    @GetMapping("/by-table")
    public ApiResponse<PageResult<ColumnAccessPolicy>> pageByTable(
            @RequestParam(required = false) String tableName,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return successPage(service.pageByTable(tableName, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<ColumnAccessPolicy> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody ColumnAccessPolicy entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody ColumnAccessPolicy entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
