package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ComplianceItemMapping;
import avicit.form.datagovernance.service.IComplianceItemMappingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/form/compliance-item-mapping")
public class ComplianceItemMappingController extends BaseController<IComplianceItemMappingService, ComplianceItemMapping> {

    @Autowired
    private IComplianceItemMappingService complianceItemMappingService;

    @Autowired
    public void configure() {
        setService(this.complianceItemMappingService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<ComplianceItemMapping>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<ComplianceItemMapping>> list() {
        return doList();
    }

    /**
     * 按合规要求 ID 查询映射（前端 /compliance-item-mapping/by-requirement/{requirementId}）
     */
    @GetMapping("/by-requirement/{requirementId}")
    public ApiResponse<PageResult<ComplianceItemMapping>> pageByRequirementId(
            @PathVariable Long requirementId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return successPage(service.pageByRequirementId(requirementId, pageNum, pageSize));
    }

    /**
     * 批量新增合规项映射（前端 POST /compliance-item-mapping/batch）
     */
    @PostMapping("/batch")
    public ApiResponse<?> batch(@RequestBody List<ComplianceItemMapping> list) {
        int n = service.batchSave(list);
        return ApiResponse.success("批量新增成功，共 " + n + " 条");
    }

    @GetMapping("/{id}")
    public ApiResponse<ComplianceItemMapping> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody ComplianceItemMapping entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody ComplianceItemMapping entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
