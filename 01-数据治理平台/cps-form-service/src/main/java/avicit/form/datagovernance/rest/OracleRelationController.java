package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.RelationDiscoveryService;
import avicit.form.datagovernance.service.RelationImportService;
import avicit.form.datagovernance.service.RelationOperationLogService;
import avicit.form.datagovernance.service.WarehouseFlowValidateService;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.common.MapUtils;
import avicit.form.datagovernance.dto.RelationAutoDiscoverRequest;
import avicit.form.datagovernance.dto.RelationBatchAddRequest;
import avicit.form.datagovernance.dto.RelationBatchApproveRequest;
import avicit.form.datagovernance.dto.RelationBatchIdsRequest;
import avicit.form.datagovernance.dto.RelationConfirmReviewRequest;
import avicit.form.datagovernance.dto.RelationImportConfirmRequest;
import avicit.form.datagovernance.dto.SqlLineageImportRequest;
import avicit.form.datagovernance.dto.TableRelationConfigCreateRequest;
import avicit.form.datagovernance.dto.TableRelationConfigUpdateRequest;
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
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Oracle 关系管理控制器
 *
 * <p><b>迁移说明（P4-1/P3）</b>：所有 @RequestBody Map 入参替换为强类型 DTO，
 * 添加 @Valid 校验注解。Service 层提供 DTO 重载方法，Controller 直接调用，
 * 不再有 Controller 层的 DTO→Map 转换代码。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-04
 */
@RestController
@RequestMapping("/api/form/relation")
public class OracleRelationController {

    @Autowired private RelationDiscoveryService relationDiscoveryService;
    @Autowired private RelationImportService relationImportService;
    @Autowired private RelationOperationLogService relationOperationLogService;
    @Autowired private WarehouseFlowValidateService warehouseFlowValidateService;

    /**
     * 自动化关系发现
     */
    @PostMapping("/auto-discover")
    public ApiResponse<?> autoDiscoverRelations(@RequestBody @Valid RelationAutoDiscoverRequest request) {
        String scanMode = request.getScanMode() != null ? request.getScanMode() : "all";
        Double confidenceThreshold = request.getConfidenceThreshold() != null
            ? request.getConfidenceThreshold()
            : 0.7;
        List<String> tablespaces = request.getTablespaces();

        Map<String, Object> discoveryResult;
        switch (scanMode) {
            case "all":
                discoveryResult = relationDiscoveryService.discoverRelations(null, confidenceThreshold);
                break;
            case "multi":
                discoveryResult = relationDiscoveryService.discoverRelationsMultiTablespace(tablespaces, confidenceThreshold);
                break;
            case "cross":
                discoveryResult = relationDiscoveryService.discoverCrossTablespaceRelations(confidenceThreshold);
                break;
            default:
                discoveryResult = relationDiscoveryService.discoverRelations(null, confidenceThreshold);
        }
        return ApiResponse.success(discoveryResult);
    }

    /**
     * 获取待人工审查的低置信度关系（支持分页）
     */
    @GetMapping("/pending-review")
    public ApiResponse<List<Map<String, Object>>> getPendingReviewRelations(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> page = relationDiscoveryService.getPendingReviewPage(keyword, pageNum, pageSize);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) page.get("data");
        int total = MapUtils.getInteger(page, "total", 0);
        return ApiResponse.page(data, total, pageNum, pageSize);
    }

    /**
     * 人工确认低置信度关系
     */
    @PostMapping("/confirm-review")
    public ApiResponse<?> confirmReview(@RequestBody @Valid RelationConfirmReviewRequest request) {
        Long relationId = request.getRelationId();
        String action = request.getAction();
        relationDiscoveryService.confirmReview(relationId, action);

        String opType = DataGovernanceConstants.REVIEW_ACTION_APPROVE_UPPER.equalsIgnoreCase(action)
                ? "CONFIRM_REVIEW_APPROVE" : "CONFIRM_REVIEW_REJECT";
        Map<String, Object> logParams = new HashMap<>();
        logParams.put("relationId", relationId);
        logParams.put("action", action);
        relationOperationLogService.logOperation(opType, null, logParams, null, null, "人工审核" + action);
        return ApiResponse.success("操作成功");
    }

    /**
     * 分页查询关系配置列表
     */
    @GetMapping("/page")
    public ApiResponse<List<Map<String, Object>>> getRelationPage(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> data = relationDiscoveryService.queryRelationPage(status, keyword, pageNum, pageSize);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list = (List<Map<String, Object>>) data.get("list");
        int total = MapUtils.getInteger(data, "total", 0);
        return ApiResponse.page(list, total, pageNum, pageSize);
    }

    /**
     * 按子表查询关系（含软删除记录）
     *
     * <p>供字段下拉「已配置/曾配置」标记按需加载，避免前端 pageSize=9999 全量拉取。
     * GET /api/form/relation/by-child-table?childTable=xxx</p>
     */
    @GetMapping("/by-child-table")
    public ApiResponse<List<Map<String, Object>>> getRelationsByChildTable(
            @RequestParam String childTable) {
        return ApiResponse.success(relationDiscoveryService.getRelationsByChildTable(childTable));
    }

    /**
     * 手动新增关系配置
     */
    @PostMapping("/add")
    public ApiResponse<?> addRelation(@RequestBody @Valid TableRelationConfigCreateRequest request) {
        boolean success = relationDiscoveryService.addManualRelation(request);
        if (success) {
            relationOperationLogService.logOperation("ADD", request.getChildTable(), null, null, null, "手动新增关系配置");
            return ApiResponse.success("新增成功");
        } else {
            return ApiResponse.fail("该关系已存在或参数不合法");
        }
    }

    /**
     * 血缘关系流向合规预检
     *
     * <p>在新增血缘关系前，校验源表（parentTable/上游）→ 目标表（childTable/下游）
     * 的分层流向是否合规。前端在选择完源表和目标表后调用此接口，
     * 根据返回结果提示用户流向是否合法。</p>
     *
     * <p>校验结果状态：
     * <ul>
     *   <li>ALLOW — 流向合法，可正常保存</li>
     *   <li>REVIEW — 跨层引用，需架构师评审</li>
     *   <li>DENY — 逆向依赖或同层互引，禁止保存</li>
     *   <li>UNKNOWN — 表分层未设置或未配置规则</li>
     *   <li>SKIP — 表名为空，跳过</li>
     * </ul></p>
     *
     * @param sourceTable 源表名（parentTable/上游）
     * @param targetTable 目标表名（childTable/下游）
     */
    @GetMapping("/check-flow")
    public ApiResponse<WarehouseFlowValidateService.FlowValidationResult> checkFlow(
            @RequestParam String sourceTable,
            @RequestParam String targetTable) {
        return ApiResponse.success(warehouseFlowValidateService.validateFlowByTables(sourceTable, targetTable));
    }

    /**
     * 编辑关系配置
     */
    @PutMapping("/update")
    public ApiResponse<?> updateRelation(@RequestBody @Valid TableRelationConfigUpdateRequest request) {
        Long id = request.getId();
        Map<String, Object> oldValue = relationDiscoveryService.getRelationById(id);
        relationDiscoveryService.updateRelation(request);
        String childTable = extractChildTable(oldValue, null);
        relationOperationLogService.logOperation("UPDATE", childTable, null, oldValue, null, "编辑关系配置");
        return ApiResponse.success("更新成功");
    }

    /**
     * 删除关系配置（软删除）
     */
    @DeleteMapping("/delete/{id}")
    public ApiResponse<?> deleteRelation(@PathVariable Long id) {
        Map<String, Object> oldValue = relationDiscoveryService.getRelationById(id);
        relationDiscoveryService.deleteRelationById(id);
        relationOperationLogService.logOperation("DELETE", extractChildTable(oldValue, null), null, oldValue, null, "删除关系配置");
        return ApiResponse.success("删除成功");
    }

    /**
     * 查询审查历史记录
     */
    @GetMapping("/review-history")
    public ApiResponse<List<Map<String, Object>>> getReviewHistory(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> page = relationDiscoveryService.getReviewHistoryByPage(action, keyword, pageNum, pageSize);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) page.get("data");
        int total = MapUtils.getInteger(page, "total", 0);
        return ApiResponse.page(data, total, pageNum, pageSize);
    }

    /**
     * 批量新增关系配置
     */
    @PostMapping("/batch-add")
    public ApiResponse<?> batchAddRelations(@RequestBody @Valid RelationBatchAddRequest request) {
        Map<String, Object> result = relationDiscoveryService.batchAdd(request);
        if (Boolean.TRUE.equals(result.get("success"))) {
            relationOperationLogService.logOperation("BATCH_ADD", request.getChildTable(), null, null, null, "批量新增关系配置");
        }
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 恢复已删除/已拒绝的关系
     */
    @PutMapping("/restore/{id}")
    public ApiResponse<?> restoreRelation(@PathVariable Long id) {
        Map<String, Object> result = relationDiscoveryService.restoreRelationById(id);
        if (Boolean.TRUE.equals(result.get("success"))) {
            Map<String, Object> existing = relationDiscoveryService.getRelationById(id);
            relationOperationLogService.logOperation("RESTORE", extractChildTable(existing, null), null, null, null, "恢复关系配置");
        }
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 批量软删除关系
     */
    @PostMapping("/batch-delete")
    public ApiResponse<?> batchDeleteRelations(@RequestBody @Valid RelationBatchIdsRequest request) {
        List<Long> ids = request.getIds();
        Map<String, Object> result = relationDiscoveryService.batchSoftDelete(ids);
        if (Boolean.TRUE.equals(result.get("success"))) {
            relationOperationLogService.logBatchOperation("BATCH_DELETE", ids, null, "批量删除关系配置");
        }
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 批量恢复关系
     */
    @PostMapping("/batch-restore")
    public ApiResponse<?> batchRestoreRelations(@RequestBody @Valid RelationBatchIdsRequest request) {
        List<Long> ids = request.getIds();
        Map<String, Object> result = relationDiscoveryService.batchRestore(ids);
        if (Boolean.TRUE.equals(result.get("success"))) {
            relationOperationLogService.logBatchOperation("BATCH_RESTORE", ids, null, "批量恢复关系配置");
        }
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 批量审批通过关系
     */
    @PostMapping("/batch-approve")
    public ApiResponse<?> batchApproveRelations(@RequestBody @Valid RelationBatchApproveRequest request) {
        List<Long> ids = request.getIds();
        String action = request.getAction() != null ? request.getAction() : "approve";
        Map<String, Object> result;
        String logType;
        if (DataGovernanceConstants.REVIEW_ACTION_REJECT.equals(action)) {
            result = relationDiscoveryService.batchReject(ids);
            logType = "BATCH_REJECT";
        } else {
            result = relationDiscoveryService.batchApprove(ids);
            logType = "BATCH_APPROVE";
        }
        if (Boolean.TRUE.equals(result.get("success"))) {
            relationOperationLogService.logBatchOperation(logType, ids, null, "批量审批关系配置");
        }
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 导入数据库已有外键约束
     */
    @PostMapping("/import-fk-constraints")
    public ApiResponse<?> importFKConstraints() {
        Map<String, Object> importResult = relationDiscoveryService.importExistingFKConstraints();
        relationOperationLogService.logOperation("IMPORT_FK", null, null, null, null, "导入数据库外键约束");
        return ApiResponse.success(importResult, "外键约束导入完成");
    }

    /**
     * 从SQL脚本解析血缘关系
     * 接收ETL SQL脚本（INSERT INTO...SELECT...FROM...JOIN...），
     * 自动提取源表→目标表的血缘关系并入库。
     */
    @PostMapping("/import-sql-lineage")
    public ApiResponse<?> importSqlLineage(@RequestBody SqlLineageImportRequest request) {
        Map<String, Object> parseResult = relationDiscoveryService.discoverFromSqlScript(request.getSqlText());
        relationOperationLogService.logOperation("IMPORT_SQL_LINEAGE", null, null, null, null,
                "SQL脚本解析血缘：" + parseResult.get("message"));
        return ApiResponse.success(parseResult, "SQL脚本血缘解析完成");
    }

    /**
     * 导入CSV关系配置（预览模式）
     */
    @PostMapping("/import-csv")
    public ApiResponse<?> importCSV(@RequestParam(value = "file", required = false) MultipartFile file,
                                     @RequestParam(value = "text", required = false) String text,
                                     @RequestParam(value = "tablespace", required = false) String tablespace) {
        String csvText;
        if (file != null && !file.isEmpty()) {
            try {
                csvText = relationImportService.parseMultipartFile(file);
            } catch (IOException e) {
                return ApiResponse.fail("读取CSV文件失败: " + e.getMessage());
            }
        } else if (text != null && !text.isEmpty()) {
            csvText = text;
        } else {
            return ApiResponse.fail("请提供CSV文件或粘贴文本");
        }
        Map<String, Object> preview = relationImportService.parseAndValidate(csvText, tablespace);
        relationOperationLogService.logOperation("IMPORT_CSV_PREVIEW", null, null, null, null, "预览CSV导入");
        return ApiResponse.success(preview);
    }

    /**
     * 确认导入关系配置
     */
    @PostMapping("/import-confirm")
    public ApiResponse<?> importConfirm(@RequestBody @Valid RelationImportConfirmRequest request) {
        List<Map<String, Object>> rows = request.getRows();
        int inserted = relationImportService.batchInsert(rows);
        relationOperationLogService.logOperation("IMPORT_CSV_CONFIRM", null, null, null, null, "确认导入 " + inserted + " 条关系");
        Map<String, Object> data = new HashMap<>();
        data.put("inserted", inserted);
        return ApiResponse.success(data);
    }

    /**
     * 下载CSV导入模板
     */
    @GetMapping("/import-template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=relation-import-template.csv");
        response.getWriter().write("\uFEFF子表,子表字段,主表,主表字段,子表表空间,主表表空间,关系类型,关系名称,置信度,备注\n");
        response.getWriter().write("ORDER_DETAIL,ORDER_ID,ORDER_MAIN,ID,CPS_BIZ,CPS_BIZ,FK,FK_ORDER_ID,0.95,订单明细关联订单主表\n");
        response.getWriter().flush();
    }

    /**
     * 数据抽样验证关系
     */
    @PostMapping("/verify-sampling/{id}")
    public ApiResponse<?> verifyRelationBySampling(@PathVariable Long id) {
        Map<String, Object> result = relationDiscoveryService.verifyRelationBySampling(id);
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                result.get("data"),
                (String) result.get("message"));
    }

    /**
     * 获取OperationLogs。
     *
     * @return ApiResponse<List<Map<String, Object>>> 结果列表
     */
    @GetMapping("/operation-logs")
    public ApiResponse<List<Map<String, Object>>> getOperationLogs(
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String childTable,
            @RequestParam(required = false) String relationId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> data;
        if (relationId != null && !relationId.isEmpty()) {
            List<Map<String, Object>> logs = relationOperationLogService.getLogsByRelationId(relationId);
            data = new HashMap<>();
            data.put("list", logs);
            data.put("total", logs.size());
        } else {
            data = relationOperationLogService.getLogsByPage(operationType, childTable, pageNum, pageSize);
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list = (List<Map<String, Object>>) data.get("list");
        int total = MapUtils.getInteger(data, "total", 0);
        return ApiResponse.page(list, total, pageNum, pageSize);
    }

    // ==================== 辅助方法 ====================

    /**
     * 从关系快照中提取子表名，用于操作日志的 childTable 字段
     *
     * <p>优先从 oldValue（旧值快照）中提取，其次从 params（新值）中提取，
     * 都无法获取时返回 null。</p>
     *
     * @param oldValue 旧值快照（可为 null）
     * @param params 新值参数（可为 null）
     * @return 子表名，或 null
     */
    private String extractChildTable(Map<String, Object> oldValue, Map<String, Object> params) {
        if (oldValue != null && oldValue.get("childTable") != null) {
            return String.valueOf(oldValue.get("childTable"));
        }
        if (params != null && params.get("childTable") != null) {
            return String.valueOf(params.get("childTable"));
        }
        return null;
    }

}
