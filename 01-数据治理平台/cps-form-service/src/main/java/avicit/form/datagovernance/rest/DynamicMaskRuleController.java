package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DynamicMaskRule;
import avicit.form.datagovernance.service.IDynamicMaskRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/dynamic-mask-rule")
public class DynamicMaskRuleController extends BaseController<IDynamicMaskRuleService, DynamicMaskRule> {

    @Autowired
    private IDynamicMaskRuleService dynamicMaskRuleService;

    @Autowired
    public void configure() {
        setService(this.dynamicMaskRuleService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<DynamicMaskRule>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<DynamicMaskRule>> list() {
        return doList();
    }

    @GetMapping("/{id}")
    public ApiResponse<DynamicMaskRule> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody DynamicMaskRule entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody DynamicMaskRule entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
