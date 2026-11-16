package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.AnomalyAlertRule;
import avicit.form.datagovernance.service.IAnomalyAlertRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/anomaly-alert-rule")
public class AnomalyAlertRuleController extends BaseController<IAnomalyAlertRuleService, AnomalyAlertRule> {

    @Autowired
    private IAnomalyAlertRuleService anomalyAlertRuleService;

    @Autowired
    public void configure() {
        setService(this.anomalyAlertRuleService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<AnomalyAlertRule>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<AnomalyAlertRule>> list() {
        return doList();
    }

    @GetMapping("/{id}")
    public ApiResponse<AnomalyAlertRule> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody AnomalyAlertRule entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody AnomalyAlertRule entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
