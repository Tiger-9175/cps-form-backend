package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.ScanResultBatchConfirmRequest;
import avicit.form.datagovernance.dto.ScanResultConfirmRequest;
import avicit.form.datagovernance.entity.ClassificationScanTask;
import avicit.form.datagovernance.entity.ClassificationScanResult;
import avicit.form.datagovernance.service.ClassificationScanService;
import avicit.form.datagovernance.service.ClassificationEngineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类分级扫描控制器
 * 管理扫描任务和扫描结果的完整生命周期
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/classification-scan")
public class ClassificationScanController {

    @Autowired
    private ClassificationScanService scanService;

    @Autowired
    private ClassificationEngineService engineService;

    // ============ 扫描任务 ============

    /** 查询所有扫描任务 */
    @GetMapping("/tasks")
    public ApiResponse<List<ClassificationScanTask>> listTasks() {
        return ApiResponse.success(scanService.findAllTasks());
    }

    /** 根据ID查询扫描任务 */
    @GetMapping("/tasks/{id}")
    public ApiResponse<ClassificationScanTask> getTaskById(@PathVariable Long id) {
        ClassificationScanTask task = scanService.findTaskById(id);
        if (task == null) {
            return ApiResponse.fail("扫描任务不存在：" + id);
        }
        return ApiResponse.success(task);
    }

    /** 创建扫描任务 */
    @PostMapping("/tasks")
    public ApiResponse<?> createTask(@RequestBody ClassificationScanTask task) {
        task.setStatus("PENDING");
        scanService.insertTask(task);
        return ApiResponse.success("任务创建成功");
    }

    /** 删除扫描任务及关联结果 */
    @DeleteMapping("/tasks/{id}")
    public ApiResponse<?> deleteTask(@PathVariable Long id) {
        scanService.deleteTask(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 启动异步扫描执行
     * 创建任务后调用此接口触发实际扫描
     */
    @PostMapping("/tasks/{id}/execute")
    public ApiResponse<?> executeScan(@PathVariable Long id) {
        ClassificationScanTask task = scanService.findTaskById(id);
        if (task == null) {
            return ApiResponse.fail("扫描任务不存在：" + id);
        }
        if ("RUNNING".equals(task.getStatus())) {
            return ApiResponse.fail("任务正在运行中，请稍后再试");
        }
        engineService.executeScan(id);
        return ApiResponse.success("扫描已启动");
    }

    /**
     * 查询扫描进度（轮询用）
     * 返回 status / totalTables / scannedTables / matchedColumns / startTime / endTime
     */
    @GetMapping("/tasks/{id}/status")
    public ApiResponse<Map<String, Object>> getTaskStatus(@PathVariable Long id) {
        ClassificationScanTask task = scanService.findTaskById(id);
        if (task == null) {
            return ApiResponse.fail("扫描任务不存在：" + id);
        }
        Map<String, Object> status = new HashMap<>();
        status.put("id", task.getId());
        status.put("status", task.getStatus());
        status.put("totalTables", task.getTotalTables());
        status.put("scannedTables", task.getScannedTables());
        status.put("matchedColumns", task.getMatchedColumns());
        status.put("startTime", task.getStartTime());
        status.put("endTime", task.getEndTime());
        status.put("errorMsg", task.getErrorMsg());
        return ApiResponse.success(status);
    }

    // ============ 扫描结果 ============

    /** 按任务ID查询扫描结果 */
    @GetMapping("/results")
    public ApiResponse<List<ClassificationScanResult>> listResults(@RequestParam Long taskId) {
        return ApiResponse.success(scanService.findResultsByTaskId(taskId));
    }

    /** 按任务ID + 状态查询 */
    @GetMapping("/results/filter")
    public ApiResponse<List<ClassificationScanResult>> listResultsByStatus(
            @RequestParam Long taskId,
            @RequestParam(defaultValue = "PENDING") String confirmStatus) {
        return ApiResponse.success(scanService.findResultsByTaskIdAndStatus(taskId, confirmStatus));
    }

    /** 根据ID查询扫描结果 */
    @GetMapping("/results/{id}")
    public ApiResponse<ClassificationScanResult> getResultById(@PathVariable Long id) {
        ClassificationScanResult result = scanService.findResultById(id);
        if (result == null) {
            return ApiResponse.fail("扫描结果不存在：" + id);
        }
        return ApiResponse.success(result);
    }

    /** 确认扫描结果（含审计日志） */
    @PutMapping("/results/{id}/confirm")
    public ApiResponse<?> confirmResult(@PathVariable Long id, @RequestBody @Valid ScanResultConfirmRequest request) {
        // confirmStatus/confirmedBy 未传时使用默认值
        String confirmStatus = request.getConfirmStatus() != null ? request.getConfirmStatus() : "CONFIRMED";
        String confirmedBy = request.getConfirmedBy() != null ? request.getConfirmedBy() : "SYSTEM";
        String confirmedGrade = request.getConfirmedGrade();
        Long confirmedCategoryId = request.getConfirmedCategoryId();

        scanService.confirmResult(id, confirmStatus, confirmedBy, confirmedGrade, confirmedCategoryId);

        // 记录审计日志
        ClassificationScanResult result = scanService.findResultById(id);
        if (result != null) {
            engineService.logScanConfirm(result, confirmedBy);
        }

        return ApiResponse.success("确认成功");
    }

    /** 批量确认扫描结果（含审计日志） */
    @PutMapping("/results/batch-confirm")
    public ApiResponse<?> batchConfirm(@RequestBody @Valid ScanResultBatchConfirmRequest request) {
        List<Long> ids = request.getIds();
        String confirmStatus = request.getConfirmStatus() != null ? request.getConfirmStatus() : "CONFIRMED";
        String confirmedBy = request.getConfirmedBy() != null ? request.getConfirmedBy() : "SYSTEM";
        String confirmedGrade = request.getConfirmedGrade();
        Long confirmedCategoryId = request.getConfirmedCategoryId();

        scanService.batchConfirmResults(ids, confirmStatus, confirmedBy, confirmedGrade, confirmedCategoryId);

        // 批量记录审计日志
        for (Long rid : ids) {
            ClassificationScanResult result = scanService.findResultById(rid);
            if (result != null) {
                engineService.logScanConfirm(result, confirmedBy);
            }
        }

        return ApiResponse.success("批量确认成功，共 " + ids.size() + " 条");
    }
}
