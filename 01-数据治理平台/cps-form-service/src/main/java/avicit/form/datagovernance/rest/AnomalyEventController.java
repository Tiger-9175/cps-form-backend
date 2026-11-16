package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.AnomalyEvent;
import avicit.form.datagovernance.service.IAnomalyEventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/form/anomaly-event")
public class AnomalyEventController extends BaseController<IAnomalyEventService, AnomalyEvent> {

    @Autowired
    private IAnomalyEventService anomalyEventService;

    @Autowired
    public void configure() {
        setService(this.anomalyEventService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<AnomalyEvent>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<AnomalyEvent>> list() {
        return doList();
    }

    // 注：以下两个自定义端点必须定义在 @GetMapping("/{id}") 之前。
    //   Spring MVC 虽按 pattern 精确度排序，但显式前置可避免"stats"/"by-severity"
    //   被 /{id} 抢先匹配后转 Long 失败（2026-09-01 修复前实测报 500）。

    /**
     * 按严重程度分页查询（前端 /anomaly-event/by-severity）
     */
    @GetMapping("/by-severity")
    public ApiResponse<PageResult<AnomalyEvent>> bySeverity(
            @RequestParam(required = false) String severity,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return successPage(anomalyEventService.pageBySeverity(severity, pageNum, pageSize));
    }

    /**
     * 异常事件统计（前端 /anomaly-event/stats）
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.success(anomalyEventService.getStats());
    }

    @GetMapping("/{id}")
    public ApiResponse<AnomalyEvent> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody AnomalyEvent entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody AnomalyEvent entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
