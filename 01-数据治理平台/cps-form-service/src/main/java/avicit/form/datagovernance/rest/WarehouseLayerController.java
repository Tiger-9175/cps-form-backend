package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.WarehouseFlowRule;
import avicit.form.datagovernance.entity.WarehouseLayerConfig;
import avicit.form.datagovernance.entity.WarehouseQualityRule;
import avicit.form.datagovernance.service.WarehouseFlowValidateService;
import avicit.form.datagovernance.service.WarehouseLayerConfigService;
import avicit.form.datagovernance.service.WarehouseQualityRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数仓分层架构管理控制器
 *
 * <p>统一入口，提供：
 * <ul>
 *   <li>Phase A：分层规范配置管理 + 表名规范校验</li>
 *   <li>Phase B：流向规则管理 + SQL 流向校验</li>
 *   <li>Phase C：质量门禁规则管理 + 质量校验执行</li>
 * </ul></p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
@RestController
@RequestMapping("/api/form/warehouse")
public class WarehouseLayerController {

    @Autowired
    private WarehouseLayerConfigService layerConfigService;

    @Autowired
    private WarehouseFlowValidateService flowValidateService;

    @Autowired
    private WarehouseQualityRuleService qualityRuleService;

    // ====== Phase A：分层规范配置管理 ======

    /**
     * 获取所有分层配置
     * GET /api/form/warehouse/layers
     */
    @GetMapping("/layers")
    public ApiResponse<List<WarehouseLayerConfig>> getAllLayers() {
        return ApiResponse.success(layerConfigService.getAllLayers());
    }

    /**
     * 获取单层配置
     * GET /api/form/warehouse/layers/{code}
     */
    @GetMapping("/layers/{code}")
    public ApiResponse<WarehouseLayerConfig> getLayerByCode(@PathVariable String code) {
        return ApiResponse.success(layerConfigService.getLayerByCode(code));
    }

    /**
     * 新增分层配置
     * POST /api/form/warehouse/layers
     */
    @PostMapping("/layers")
    public ApiResponse<?> createLayer(@RequestBody WarehouseLayerConfig config) {
        layerConfigService.createLayer(config);
        return ApiResponse.success("新增成功");
    }

    /**
     * 更新分层配置
     * PUT /api/form/warehouse/layers/{id}
     */
    @PutMapping("/layers/{id}")
    public ApiResponse<?> updateLayer(@PathVariable Long id, @RequestBody WarehouseLayerConfig config) {
        config.setId(id);
        layerConfigService.updateLayer(config);
        return ApiResponse.success("更新成功");
    }

    /**
     * 删除分层配置
     * DELETE /api/form/warehouse/layers/{id}
     */
    @DeleteMapping("/layers/{id}")
    public ApiResponse<?> deleteLayer(@PathVariable Long id) {
        layerConfigService.deleteLayer(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 校验表名是否符合分层规范
     * POST /api/form/warehouse/validate/name
     */
    @PostMapping("/validate/name")
    public ApiResponse<WarehouseLayerConfigService.ValidationResult> validateTableName(
            @RequestParam String tableName,
            @RequestParam String layerCode) {
        return ApiResponse.success(layerConfigService.validateTableName(tableName, layerCode));
    }

    // ====== Phase B：流向规则管理 + SQL 校验 ======

    /**
     * 获取所有流向规则
     * GET /api/form/warehouse/flow-rules
     */
    @GetMapping("/flow-rules")
    public ApiResponse<List<WarehouseFlowRule>> getAllFlowRules() {
        return ApiResponse.success(flowValidateService.getAllFlowRules());
    }

    /**
     * 新增流向规则
     * POST /api/form/warehouse/flow-rules
     */
    @PostMapping("/flow-rules")
    public ApiResponse<?> createFlowRule(@RequestBody WarehouseFlowRule rule) {
        flowValidateService.createFlowRule(rule);
        return ApiResponse.success("新增成功");
    }

    /**
     * 更新流向规则
     * PUT /api/form/warehouse/flow-rules/{id}
     */
    @PutMapping("/flow-rules/{id}")
    public ApiResponse<?> updateFlowRule(@PathVariable Long id, @RequestBody WarehouseFlowRule rule) {
        rule.setId(id);
        flowValidateService.updateFlowRule(rule);
        return ApiResponse.success("更新成功");
    }

    /**
     * 删除流向规则
     * DELETE /api/form/warehouse/flow-rules/{id}
     */
    @DeleteMapping("/flow-rules/{id}")
    public ApiResponse<?> deleteFlowRule(@PathVariable Long id) {
        flowValidateService.deleteFlowRule(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 校验 SQL 的分层流向
     * POST /api/form/warehouse/validate/flow
     *
     * <p>传入 SQL 语句，引擎自动解析源表和目标表，校验流向是否合法。
     * 返回校验结果（ALLOW/REVIEW/DENY/UNKNOWN）和逐条检查明细。</p>
     */
    @PostMapping("/validate/flow")
    public ApiResponse<WarehouseFlowValidateService.FlowValidationResult> validateFlow(
            @RequestBody FlowValidateRequest request) {
        return ApiResponse.success(flowValidateService.validateSql(request.getSql()));
    }

    // ====== Phase C：质量门禁规则管理 + 质量校验执行 ======

    /**
     * 获取所有质量门禁规则
     * GET /api/form/warehouse/quality-rules
     *
     * @param layerCode 可选，按分层过滤
     * @deprecated 2026-11-13：前端无调用方（前端「数仓规则」页走 {@code /quality/rules}）。
     *             保留兼容外部调用，计划下个版本随 {@link WarehouseQualityRuleService} 一并删除。
     */
    @Deprecated
    @GetMapping("/quality-rules")
    public ApiResponse<List<WarehouseQualityRule>> getQualityRules(
            @RequestParam(required = false) String layerCode) {
        if (layerCode != null && !layerCode.isEmpty()) {
            return ApiResponse.success(qualityRuleService.getRulesByLayer(layerCode));
        }
        return ApiResponse.success(qualityRuleService.getAllRules());
    }

    /**
     * 新增质量门禁规则
     * POST /api/form/warehouse/quality-rules
     */
    @PostMapping("/quality-rules")
    public ApiResponse<?> createQualityRule(@RequestBody WarehouseQualityRule rule) {
        qualityRuleService.createRule(rule);
        return ApiResponse.success("新增成功");
    }

    /**
     * 更新质量门禁规则
     * PUT /api/form/warehouse/quality-rules/{id}
     */
    @PutMapping("/quality-rules/{id}")
    public ApiResponse<?> updateQualityRule(@PathVariable Long id, @RequestBody WarehouseQualityRule rule) {
        rule.setId(id);
        qualityRuleService.updateRule(rule);
        return ApiResponse.success("更新成功");
    }

    /**
     * 删除质量门禁规则
     * DELETE /api/form/warehouse/quality-rules/{id}
     */
    @DeleteMapping("/quality-rules/{id}")
    public ApiResponse<?> deleteQualityRule(@PathVariable Long id) {
        qualityRuleService.deleteRule(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 执行质量门禁检查
     * POST /api/form/warehouse/quality/check
     *
     * <p>传入表名，引擎自动查询该表的数仓分层，
     * 执行该分层所有启用的质量规则，返回逐条检查结果和总体门禁状态。</p>
     *
     * @param request 质量检查请求（含 tableName）
     */
    @PostMapping("/quality/check")
    public ApiResponse<WarehouseQualityRuleService.QualityCheckResult> executeQualityCheck(
            @RequestBody QualityCheckRequest request) {
        return ApiResponse.success(qualityRuleService.executeCheck(request.getTableName()));
    }

    /**
     * 流向校验请求 DTO
     */
    public static class FlowValidateRequest {
        private String sql;

        public String getSql() { return sql; }
        public void setSql(String sql) { this.sql = sql; }
    }

    /**
     * 质量门禁检查请求 DTO
     */
    public static class QualityCheckRequest {
        private String tableName;

        public String getTableName() { return tableName; }
        public void setTableName(String tableName) { this.tableName = tableName; }
    }
}
