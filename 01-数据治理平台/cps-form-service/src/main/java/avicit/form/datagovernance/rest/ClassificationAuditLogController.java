package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.ClassificationAuditLog;
import avicit.form.datagovernance.service.ClassificationAuditLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 审计日志控制器 (CLASSIFICATION_AUDIT_LOG)
 * 记录所有分类分级变更的完整审计轨迹
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/classification-audit")
public class ClassificationAuditLogController {

    @Autowired
    private ClassificationAuditLogService auditLogService;

    /** 查询所有审计日志 */
    @GetMapping
    public ApiResponse<List<ClassificationAuditLog>> list() {
        return ApiResponse.success(auditLogService.findAll());
    }

    /** 按目标类型+ID查询 */
    @GetMapping("/target")
    public ApiResponse<List<ClassificationAuditLog>> findByTarget(
            @RequestParam String targetType,
            @RequestParam Long targetId) {
        return ApiResponse.success(auditLogService.findByTarget(targetType, targetId));
    }

    /** 按表名查询 */
    @GetMapping("/table/{tableName}")
    public ApiResponse<List<ClassificationAuditLog>> findByTableName(@PathVariable String tableName) {
        return ApiResponse.success(auditLogService.findByTableName(tableName));
    }

    /** 按操作类型查询 */
    @GetMapping("/operation/{operationType}")
    public ApiResponse<List<ClassificationAuditLog>> findByOperationType(
            @PathVariable String operationType) {
        return ApiResponse.success(auditLogService.findByOperationType(operationType));
    }

    /** 按时间范围查询 */
    @GetMapping("/range")
    public ApiResponse<List<ClassificationAuditLog>> findByTimeRange(
            @RequestParam String startTime,
            @RequestParam String endTime) {
        return ApiResponse.success(auditLogService.findByTimeRange(startTime, endTime));
    }

    /** 根据ID查询 */
    @GetMapping("/{id}")
    public ApiResponse<ClassificationAuditLog> getById(@PathVariable Long id) {
        ClassificationAuditLog log = auditLogService.findById(id);
        if (log == null) {
            return ApiResponse.fail("审计记录不存在：" + id);
        }
        return ApiResponse.success(log);
    }
}
