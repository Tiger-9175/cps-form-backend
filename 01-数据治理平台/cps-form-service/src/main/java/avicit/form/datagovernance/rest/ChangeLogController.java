package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.ChangeBatchConfirmRequest;
import avicit.form.datagovernance.dto.ChangeBatchRejectRequest;
import avicit.form.datagovernance.dto.ChangeLogQueryDTO;
import avicit.form.datagovernance.dto.ChangeMonitorRuleCreateRequest;
import avicit.form.datagovernance.dto.ChangeMonitorRuleUpdateRequest;
import avicit.form.datagovernance.entity.ChangeLog;
import avicit.form.datagovernance.entity.ChangeMonitorRule;
import avicit.form.datagovernance.service.IChangeLogService;
import avicit.form.datagovernance.service.IChangeMonitorRuleService;
import avicit.form.datagovernance.service.ISchemaMonitorService;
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
 * 变更日志 Controller
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class ChangeLogController {

    @Autowired
    private IChangeLogService changeLogService;

    @Autowired
    private IChangeMonitorRuleService changeMonitorRuleService;

    @Autowired
    private ISchemaMonitorService schemaMonitorService;

    /**
     * 分页查询变更日志（前端调用 GET /changes/page）
     */
    @GetMapping("/changes/page")
    public ApiResponse<List<Map<String, Object>>> getChangeLogPage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        ChangeLogQueryDTO query = new ChangeLogQueryDTO();
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        List<Map<String, Object>> changes = changeLogService.queryChangeLogList(query);
        int total = changeLogService.countChangeLogList(query);
        return ApiResponse.page(changes, total,
                Math.max(query.getPageNum(), 1),
                Math.max(query.getPageSize(), 20));
    }

    /**
     * 确认变更（前端调用 POST /changes/{id}/confirm）
     */
    @PostMapping("/changes/{id}/confirm")
    public ApiResponse<?> confirmChange(@PathVariable Long id) {
        ChangeLog change = new ChangeLog();
        change.setId(id);
        change.setStatus("CONFIRMED");
        schemaMonitorService.confirmChange(change);
        return ApiResponse.success("确认成功");
    }

    /**
     * 标记异议（前端调用 POST /changes/{id}/reject）
     */
    @PostMapping("/changes/{id}/reject")
    public ApiResponse<?> rejectChange(@PathVariable Long id) {
        ChangeLog change = new ChangeLog();
        change.setId(id);
        change.setStatus("OBJECTION");
        schemaMonitorService.rejectChange(change);
        return ApiResponse.success("异议已标记");
    }

    /**
     * 取消异议（前端调用 POST /changes/{id}/cancel-objection）
     */
    @PostMapping("/changes/{id}/cancel-objection")
    public ApiResponse<?> cancelObjection(@PathVariable Long id) {
        ChangeLog change = new ChangeLog();
        change.setId(id);
        change.setStatus("PENDING");
        schemaMonitorService.cancelObjection(change);
        return ApiResponse.success("异议已取消");
    }

    /**
     * 批量确认变更（前端发送 { ids: [...] } 格式）
     */
    @PostMapping("/changes/batch-confirm")
    public ApiResponse<?> batchConfirm(@RequestBody @Valid ChangeBatchConfirmRequest request) {
        // Service 方法已强类型化为 List<Long>，直接透传
        schemaMonitorService.batchConfirmChanges(request.getIds());
        return ApiResponse.success("批量确认成功");
    }

    /**
     * 批量标记异议（前端发送 { ids: [...], remark: "..." } 格式）
     */
    @PostMapping("/changes/batch-reject")
    public ApiResponse<?> batchReject(@RequestBody @Valid ChangeBatchRejectRequest request) {
        // Service 方法已强类型化为 (List<Long>, String)，直接透传；remark 默认空字符串
        String remark = request.getRemark() == null ? "" : request.getRemark();
        schemaMonitorService.batchRejectChanges(request.getIds(), remark);
        return ApiResponse.success("批量异议已标记");
    }

    /**
     * 获取监控规则列表（前端调用 GET /changes/monitor-rules）
     */
    @GetMapping("/changes/monitor-rules")
    public ApiResponse<List<ChangeMonitorRule>> getMonitorRules() {
        List<ChangeMonitorRule> rules = changeMonitorRuleService.getAllRules();
        return ApiResponse.success(rules);
    }

    /**
     * 执行监控规则
     */
    @PostMapping("/changes/monitor-rules/{id}/execute")
    public ApiResponse<?> executeMonitorRule(
            @PathVariable Long id,
            @RequestParam(defaultValue = "admin") String operator) {
        Map<String, Object> result = changeMonitorRuleService.executeRule(id, operator);
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 新增监控规则（前端调用 POST /changes/monitor-rules）
     *
     * @param request 规则参数 DTO
     * @return 操作结果
     */
    @PostMapping("/changes/monitor-rules")
    public ApiResponse<?> createMonitorRule(@RequestBody @Valid ChangeMonitorRuleCreateRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        changeMonitorRuleService.createRule(request);
        return ApiResponse.success("监控规则创建成功");
    }

    /**
     * 更新监控规则（前端调用 PUT /changes/monitor-rules/{id}）
     *
     * @param id      规则ID
     * @param request 规则参数 DTO
     * @return 操作结果
     */
    @PutMapping("/changes/monitor-rules/{id}")
    public ApiResponse<?> updateMonitorRule(
            @PathVariable Long id,
            @RequestBody @Valid ChangeMonitorRuleUpdateRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        changeMonitorRuleService.updateRule(id, request);
        return ApiResponse.success("监控规则更新成功");
    }

    /**
     * 删除监控规则（前端调用 DELETE /changes/monitor-rules/{id}）
     *
     * @param id 规则ID
     * @return 操作结果
     */
    @DeleteMapping("/changes/monitor-rules/{id}")
    public ApiResponse<?> deleteMonitorRule(@PathVariable Long id) {
        changeMonitorRuleService.deleteRule(id);
        return ApiResponse.success("监控规则删除成功");
    }
}
