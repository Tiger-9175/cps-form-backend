package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ComplianceRequirement;
import avicit.form.datagovernance.service.IComplianceRequirementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/compliance-requirement")
public class ComplianceRequirementController extends BaseController<IComplianceRequirementService, ComplianceRequirement> {

    @Autowired
    private IComplianceRequirementService complianceRequirementService;

    @Autowired
    public void configure() {
        setService(this.complianceRequirementService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<ComplianceRequirement>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<ComplianceRequirement>> list() {
        return doList();
    }

    @GetMapping("/{id}")
    public ApiResponse<ComplianceRequirement> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody ComplianceRequirement entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody ComplianceRequirement entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
