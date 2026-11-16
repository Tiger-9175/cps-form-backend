package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DataValueAssessment;
import avicit.form.datagovernance.service.IDataValueAssessmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/data-value-assessment")
public class DataValueAssessmentController extends BaseController<IDataValueAssessmentService, DataValueAssessment> {
    @Autowired
    private IDataValueAssessmentService dataValueAssessmentService;

    @Autowired
    public void configure() { setService(this.dataValueAssessmentService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<DataValueAssessment>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<DataValueAssessment>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<DataValueAssessment> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody DataValueAssessment entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody DataValueAssessment entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
