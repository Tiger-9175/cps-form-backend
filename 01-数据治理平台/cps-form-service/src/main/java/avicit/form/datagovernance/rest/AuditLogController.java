package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.AuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 安全审计日志 REST 控制器
 * 提供审计日志的分页查询、统计概览与导出接口
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@RestController
@RequestMapping("/api/form/audit")
public class AuditLogController {

    @Autowired
    private AuditLogService auditLogService;

    /**
     * 分页查询审计日志
     *
     * @param startTime     开始时间 (可选)
     * @param endTime       结束时间 (可选)
     * @param operationType 操作类型 (可选)
     * @param userName      用户名 (可选)
     * @param tableName     表名 (可选)
     * @param pageNum       页码，默认1
     * @param pageSize      每页条数，默认20
     * @return 分页审计日志数据
     */
    @GetMapping("/logs")
    public ApiResponse<Map<String, Object>> getAuditLogs(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String tableName,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {

        Map<String, Object> result = auditLogService.getAuditLogs(
                startTime, endTime, operationType, userName, tableName, pageNum, pageSize);
        return ApiResponse.success(result);
    }

    /**
     * 获取审计统计概览
     *
     * @param days 统计天数，默认30
     * @return 操作类型分布 + 每日趋势
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getAuditStats(
            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(auditLogService.getAuditStats(days));
    }

    /**
     * 导出审计日志
     *
     * @param startTime     开始时间 (可选)
     * @param endTime       结束时间 (可选)
     * @param operationType 操作类型 (可选)
     * @param userName      用户名 (可选)
     * @param tableName     表名 (可选)
     * @return 审计日志列表（JSON格式）
     */
    @GetMapping("/logs/export")
    public ApiResponse<List<Map<String, Object>>> exportAuditLogs(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String tableName) {

        List<Map<String, Object>> list = auditLogService.exportAuditLogs(
                startTime, endTime, operationType, userName, tableName);
        return ApiResponse.success(list);
    }

    /**
     * 预览待清理日志数量
     *
     * @param beforeDate 截止日期（格式：YYYY-MM-DD），清理此日期之前的日志
     * @return 待清理的记录数
     */
    @GetMapping("/logs/cleanup-preview")
    public ApiResponse<Map<String, Object>> previewCleanup(
            @RequestParam String beforeDate) {
        int count = auditLogService.countLogsBefore(beforeDate);
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("beforeDate", beforeDate);
        result.put("count", count);
        result.put("message", count > 0
                ? "共 " + count + " 条 " + beforeDate + " 之前的日志将被清理（会先备份为 CSV）"
                : "没有需要清理的日志");
        return ApiResponse.success(result);
    }

    /**
     * 备份并清理过期审计日志
     *
     * <p>先将要清理的日志导出为 CSV 备份文件，备份成功后再从数据库删除。
     * 备份文件存储在 audit.backup.dir 配置的目录中（默认 ./backup/audit）。</p>
     *
     * @param beforeDate     清理此日期之前的日志（格式：YYYY-MM-DD）
     * @param backupFileName 备份文件名（可选，不传则自动生成时间戳文件名）
     * @return 备份路径、导出数量、删除数量、耗时
     */
    @PostMapping("/logs/cleanup")
    public ApiResponse<Map<String, Object>> backupAndCleanup(
            @RequestParam String beforeDate,
            @RequestParam(required = false) String backupFileName) {
        Map<String, Object> result = auditLogService.backupAndCleanup(beforeDate, backupFileName);
        return ApiResponse.success(result);
    }
}
