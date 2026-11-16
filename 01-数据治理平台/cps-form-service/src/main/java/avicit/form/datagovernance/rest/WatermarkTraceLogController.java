package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.WatermarkTraceLog;
import avicit.form.datagovernance.service.IWatermarkTraceLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/form/watermark-trace-log")
public class WatermarkTraceLogController extends BaseController<IWatermarkTraceLogService, WatermarkTraceLog> {

    @Autowired
    private IWatermarkTraceLogService watermarkTraceLogService;

    @Autowired
    public void configure() {
        setService(this.watermarkTraceLogService);
    }

    @GetMapping("/page")
    public ApiResponse<PageResult<WatermarkTraceLog>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return doPage(pageNum, pageSize);
    }

    @GetMapping("/list")
    public ApiResponse<java.util.List<WatermarkTraceLog>> list() {
        return doList();
    }

    // 注：以下两个端点必须定义在 @GetMapping("/{id}") 之前。
    //   "trace" 是单段静态路径，若被 /{id} 抢先匹配会转 Long 失败
    //   （2026-09-01 修复前实测：Spring 返回 405，被异常处理器包装成 500，掩盖了"端点不存在"的真相）。

    /**
     * 按水印 ID 分页查询溯源日志（前端 GET /watermark-trace-log/by-watermark/{watermarkId}）
     */
    @GetMapping("/by-watermark/{watermarkId}")
    public ApiResponse<PageResult<WatermarkTraceLog>> byWatermark(
            @PathVariable Long watermarkId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return successPage(watermarkTraceLogService.pageByWatermark(watermarkId, pageNum, pageSize));
    }

    /**
     * 水印溯源（前端 POST /watermark-trace-log/trace，body: { "markContent": "..." }）
     * 未命中时 data 为 null，前端据此提示"未找到该水印的泄露记录"。
     */
    @PostMapping("/trace")
    public ApiResponse<WatermarkTraceLog> trace(@RequestBody Map<String, String> body) {
        String markContent = (body == null) ? null : body.get("markContent");
        return ApiResponse.success(watermarkTraceLogService.trace(markContent));
    }

    @GetMapping("/{id}")
    public ApiResponse<WatermarkTraceLog> getById(@PathVariable Long id) {
        return doGetById(id);
    }

    @PostMapping
    public ApiResponse<?> save(@RequestBody WatermarkTraceLog entity) {
        return doSave(entity);
    }

    @PutMapping
    public ApiResponse<?> update(@RequestBody WatermarkTraceLog entity) {
        return doUpdate(entity);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> remove(@PathVariable Long id) {
        return doRemove(id);
    }
}
