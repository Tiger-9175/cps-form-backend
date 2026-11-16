package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.DynamicMaskLog;
import avicit.form.datagovernance.service.IDynamicMaskLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/form/dynamic-mask-log")
public class DynamicMaskLogController extends BaseController<IDynamicMaskLogService, DynamicMaskLog> {

    @Autowired
    private IDynamicMaskLogService dynamicMaskLogService;

    @Autowired
    public void configure() {
        setService(this.dynamicMaskLogService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<DynamicMaskLog>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<DynamicMaskLog>> list() {
        return doList();
    }

    /**
     * 按脱敏规则 ID 查询执行日志（前端 /dynamic-mask-log/by-rule/{ruleId}）
     */
    @GetMapping("/by-rule/{ruleId}")
    public ApiResponse<PageResult<DynamicMaskLog>> pageByRuleId(
            @PathVariable Long ruleId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return successPage(service.pageByRuleId(ruleId, pageNum, pageSize));
    }

    /**
     * 按时间范围查询脱敏执行日志（前端 /dynamic-mask-log/by-time）
     */
    @GetMapping("/by-time")
    public ApiResponse<PageResult<DynamicMaskLog>> pageByTimeRange(
            @RequestParam(required = false) String startTime, @RequestParam(required = false) String endTime,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return successPage(service.pageByTimeRange(startTime, endTime, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<DynamicMaskLog> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody DynamicMaskLog entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody DynamicMaskLog entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
