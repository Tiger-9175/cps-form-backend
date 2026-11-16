package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.QualitySpcResult;
import avicit.form.datagovernance.service.IQualitySpcResultService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/form/quality-spc-result")
public class QualitySpcResultController extends BaseController<IQualitySpcResultService, QualitySpcResult> {
    @Autowired
    private IQualitySpcResultService qualitySpcResultService;

    @Autowired
    public void configure() { setService(this.qualitySpcResultService); }

    @GetMapping("/page")
    public ApiResponse<PageResult<QualitySpcResult>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    /**
     * 重算 SPC 控制图数据（P1 建设，2026-08-31）
     *
     * <p>POST /api/form/quality-spc-result/recalc?ruleId=1&amp;days=30
     * 基于 DG_QUALITY_ISSUE 按天聚合该规则日新增问题数，计算控制限与判异，
     * 幂等写入并返回 SPC 点序列。</p>
     */
    @PostMapping("/recalc")
    public ApiResponse<java.util.List<QualitySpcResult>> recalc(
            @RequestParam Long ruleId,
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(qualitySpcResultService.recalculate(ruleId, days));
    }

    /**
     * 按规则查询 SPC 点（P1 建设，2026-08-31）
     *
     * <p>GET /api/form/quality-spc-result/list-by-rule?ruleId=1&amp;days=30
     * 返回按 CHECK_DATE 升序的 SPC 点。</p>
     */
    @GetMapping("/list-by-rule")
    public ApiResponse<java.util.List<QualitySpcResult>> listByRule(
            @RequestParam Long ruleId,
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(qualitySpcResultService.listByRule(ruleId, days));
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<QualitySpcResult>> list() { return doList(); }

    @GetMapping("/{id}")
    public ApiResponse<QualitySpcResult> getById(@PathVariable Long id) { return doGetById(id); }

    @PostMapping
    public ApiResponse<?> save(@RequestBody QualitySpcResult entity) { return doSave(entity); }

    @PutMapping
    public ApiResponse<?> update(@RequestBody QualitySpcResult entity) { return doUpdate(entity); }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) { return doRemove(id); }
}
