package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.QualityIssueRca;
import avicit.form.datagovernance.service.IQualityIssueRcaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/quality-issue-rca")
public class QualityIssueRcaController extends BaseController<IQualityIssueRcaService, QualityIssueRca> {
    @Autowired
    private IQualityIssueRcaService qualityIssueRcaService;

    @Autowired
    public void configure() { setService(this.qualityIssueRcaService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<QualityIssueRca>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<QualityIssueRca>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<QualityIssueRca> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody QualityIssueRca entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody QualityIssueRca entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
