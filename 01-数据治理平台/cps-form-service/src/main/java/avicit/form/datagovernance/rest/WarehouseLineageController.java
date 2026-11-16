package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.WarehouseLineage;
import avicit.form.datagovernance.service.WarehouseLineageService;
import avicit.form.datagovernance.service.WarehouseLineageService.ImpactAnalysisResult;
import avicit.form.datagovernance.service.WarehouseLineageService.ImpactNode;
import avicit.form.datagovernance.service.WarehouseLineageService.ParseResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 数仓分层血缘管理控制器
 *
 * <p>Phase-D 统一入口，提供：
 * <ul>
 *   <li>血缘 CRUD — 查询/新增/更新/删除/验证</li>
 *   <li>SQL 自动解析 — 从 SQL 脚本解析并入库表级+列级血缘</li>
 *   <li>影响分析 — BFS 遍历下游影响链</li>
 *   <li>溯源分析 — BFS 追溯上游数据来源</li>
 * </ul></p>
 *
 * @author datagovernance Team
 * @since 2026-08-02
 */
@RestController
@RequestMapping("/api/form/warehouse")
public class WarehouseLineageController {

    @Autowired
    private WarehouseLineageService warehouseLineageService;

    // ====== 血缘 CRUD ======

    /**
     * 获取所有有效血缘
     * GET /api/form/warehouse/lineage/all
     */
    @GetMapping("/lineage/all")
    public ApiResponse<List<WarehouseLineage>> getAllLineage() {
        return ApiResponse.success(warehouseLineageService.getAllLineage());
    }

    /**
     * 按ID查询血缘详情
     * GET /api/form/warehouse/lineage/{id}
     */
    @GetMapping("/lineage/{id}")
    public ApiResponse<WarehouseLineage> getLineageById(@PathVariable Long id) {
        return ApiResponse.success(warehouseLineageService.getLineageById(id));
    }

    /**
     * 查询指定表的上游血缘（溯源）
     * GET /api/form/warehouse/lineage/upstream?tableName=xxx
     */
    @GetMapping("/lineage/upstream")
    public ApiResponse<List<WarehouseLineage>> getUpstreamLineage(@RequestParam String tableName) {
        return ApiResponse.success(warehouseLineageService.getUpstreamLineage(tableName));
    }

    /**
     * 查询指定表的下游血缘
     * GET /api/form/warehouse/lineage/downstream?tableName=xxx
     */
    @GetMapping("/lineage/downstream")
    public ApiResponse<List<WarehouseLineage>> getDownstreamLineage(@RequestParam String tableName) {
        return ApiResponse.success(warehouseLineageService.getDownstreamLineage(tableName));
    }

    /**
     * 按分层查询血缘
     * GET /api/form/warehouse/lineage/by-layer?layerCode=ODS
     */
    @GetMapping("/lineage/by-layer")
    public ApiResponse<List<WarehouseLineage>> getLineageByLayer(@RequestParam String layerCode) {
        return ApiResponse.success(warehouseLineageService.getLineageByLayer(layerCode.toUpperCase()));
    }

    /**
     * 按来源类型查询血缘
     * GET /api/form/warehouse/lineage/by-source?source=AUTO_PARSE
     */
    @GetMapping("/lineage/by-source")
    public ApiResponse<List<WarehouseLineage>> getLineageBySource(@RequestParam String source) {
        return ApiResponse.success(warehouseLineageService.getLineageBySource(source));
    }

    /**
     * 新增血缘（人工配置）
     * POST /api/form/warehouse/lineage
     */
    @PostMapping("/lineage")
    public ApiResponse<?> createLineage(@RequestBody WarehouseLineage record) {
        warehouseLineageService.createLineage(record);
        return ApiResponse.success("新增成功");
    }

    /**
     * 更新血缘
     * PUT /api/form/warehouse/lineage/{id}
     */
    @PutMapping("/lineage/{id}")
    public ApiResponse<?> updateLineage(@PathVariable Long id, @RequestBody WarehouseLineage record) {
        record.setId(id);
        warehouseLineageService.updateLineage(record);
        return ApiResponse.success("更新成功");
    }

    /**
     * 软删除血缘
     * DELETE /api/form/warehouse/lineage/{id}
     */
    @DeleteMapping("/lineage/{id}")
    public ApiResponse<?> deleteLineage(@PathVariable Long id) {
        warehouseLineageService.invalidateLineage(id);
        return ApiResponse.success("删除成功");
    }

    /**
     * 标记血缘已验证
     * PUT /api/form/warehouse/lineage/{id}/verify
     */
    @PutMapping("/lineage/{id}/verify")
    public ApiResponse<?> verifyLineage(@PathVariable Long id) {
        warehouseLineageService.verifyLineage(id);
        return ApiResponse.success("验证成功");
    }

    // ====== SQL 自动解析采集 ======

    /**
     * 从 SQL 脚本解析并保存血缘关系
     * POST /api/form/warehouse/lineage/parse
     *
     * <p>传入 ETL SQL 脚本，引擎自动解析：
     * <ul>
     *   <li>INSERT INTO ... SELECT 中的源表→目标表映射</li>
     *   <li>列清单匹配时的列级映射（按位置一一对应）</li>
     *   <li>自动查询 DG_TABLE_BUSINESS_META 补全分层信息</li>
     * </ul>
     * 解析完成后自动去重入库，返回解析统计。</p>
     *
     * @param request SQL解析请求（含 sql 脚本和可选 taskName）
     */
    @PostMapping("/lineage/parse")
    public ApiResponse<ParseResult> parseSqlLineage(@RequestBody LineageParseRequest request) {
        return ApiResponse.success(
                warehouseLineageService.parseAndSaveLineage(request.getSql(), request.getTaskName()));
    }

    // ====== 影响分析 & 溯源 ======

    /**
     * 影响分析：查询目标表变更的下游影响范围
     * GET /api/form/warehouse/lineage/impact/{tableName}?maxDepth=5
     *
     * <p>BFS 遍历血缘图，沿 SOURCE→TARGET 方向向下游扩展，
     * 返回受影响表列表及统计信息。</p>
     */
    @GetMapping("/lineage/impact/{tableName}")
    public ApiResponse<ImpactAnalysisResult> analyzeImpact(
            @PathVariable String tableName,
            @RequestParam(defaultValue = "5") int maxDepth) {
        return ApiResponse.success(warehouseLineageService.analyzeImpact(tableName, maxDepth));
    }

    /**
     * 溯源分析：追溯目标表的数据来源链路
     * GET /api/form/warehouse/lineage/trace/{tableName}?maxDepth=5
     *
     * <p>沿血缘图向上游追溯，返回上游表列表。</p>
     */
    @GetMapping("/lineage/trace/{tableName}")
    public ApiResponse<List<ImpactNode>> traceSource(
            @PathVariable String tableName,
            @RequestParam(defaultValue = "5") int maxDepth) {
        return ApiResponse.success(warehouseLineageService.traceSource(tableName, maxDepth));
    }

    // ====== 请求/响应 DTO ======

    /**
     * SQL 血缘解析请求
     */
    public static class LineageParseRequest {
        private String sql;
        private String taskName;

        public String getSql() { return sql; }
        public void setSql(String sql) { this.sql = sql; }

        public String getTaskName() { return taskName; }
        public void setTaskName(String taskName) { this.taskName = taskName; }
    }
}
