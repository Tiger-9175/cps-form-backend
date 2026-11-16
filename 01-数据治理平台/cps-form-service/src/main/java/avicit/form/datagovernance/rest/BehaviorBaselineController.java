package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.BehaviorBaseline;
import avicit.form.datagovernance.service.IBehaviorBaselineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/behavior-baseline")
public class BehaviorBaselineController extends BaseController<IBehaviorBaselineService, BehaviorBaseline> {

    @Autowired
    private IBehaviorBaselineService behaviorBaselineService;

    @Autowired
    public void configure() {
        setService(this.behaviorBaselineService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<BehaviorBaseline>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<BehaviorBaseline>> list() {
        return doList();
    }

    @GetMapping("/{id}")
    public ApiResponse<BehaviorBaseline> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody BehaviorBaseline entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody BehaviorBaseline entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
