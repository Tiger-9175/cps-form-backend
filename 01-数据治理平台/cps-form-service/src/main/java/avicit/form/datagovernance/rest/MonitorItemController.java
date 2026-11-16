package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.QualityMonitorItem;
import avicit.form.datagovernance.service.QualityMonitorItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 监控条目管理 Controller
 *
 * <p>监控条目是「检查任务」的唯一范围来源，实现"检查严格按监控配置执行"。
 * 提供三类能力：</p>
 * <ol>
 *   <li><b>依据清单</b>：标准驱动字段（{@code /standard-fields}）、
 *       孤立表（{@code /orphan-tables}）—— 生成条目的来源，可先预览再生成</li>
 *   <li><b>条目生成</b>：{@code /generate} 一键把依据清单落为监控条目（幂等）</li>
 *   <li><b>条目维护</b>：分页查询、启停、删除</li>
 * </ol>
 *
 * <p>操作人取自请求头 {@code X-User-Id}，用于留痕（与受控库清单保持一致）。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@RestController
@RequestMapping("/api/form/monitor-item")
public class MonitorItemController {

    /** 监控条目服务 */
    @Autowired
    private QualityMonitorItemService monitorItemService;

    // ==================== 一、依据清单 ====================

    /**
     * 标准驱动清单：绑定了标准条目的字段。
     *
     * <p>GET /api/form/monitor-item/standard-fields</p>
     *
     * @return 字段清单（含标准名/标准类型/推导出的检查项）
     */
    @GetMapping("/standard-fields")
    public ApiResponse<List<Map<String, Object>>> listStandardFields() {
        return ApiResponse.success(monitorItemService.listStandardFields());
    }

    /**
     * 孤表清单：无关系配置 ∪ 无真实外键。
     *
     * <p>GET /api/form/monitor-item/orphan-tables</p>
     *
     * @return 孤表清单（含孤立类型与推导出的检查项）
     */
    @GetMapping("/orphan-tables")
    public ApiResponse<List<Map<String, Object>>> listOrphanTables() {
        return ApiResponse.success(monitorItemService.listOrphanTables());
    }

    /**
     * 检查范围预览（P1-5）：启用条目覆盖的表数与样例。
     *
     * <p>GET /api/form/monitor-item/scope-preview</p>
     * <p>口径与检查引擎 {@code scopeType='MONITOR_CONFIG'} 一致，
     * 供前端展示"本次将扫描 N 张表"。</p>
     *
     * @return 预览数据
     */
    @GetMapping("/scope-preview")
    public ApiResponse<Map<String, Object>> scopePreview() {
        return ApiResponse.success(monitorItemService.scopePreview());
    }

    // ==================== 二、条目生成 ====================

    /**
     * 依据清单生成监控条目。
     *
     * <p>POST /api/form/monitor-item/generate</p>
     * <p>请求体：{"sourceType": "STANDARD_FIELD|ORPHAN_TABLE|空(两类都生成)", "reset": false}</p>
     *
     * @param body     请求体（sourceType / reset）
     * @param operator 操作人（请求头 X-User-Id）
     * @return 生成结果：candidateTotal / generated / skipped / removed / details
     */
    @PostMapping("/generate")
    public ApiResponse<Map<String, Object>> generate(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        String sourceType = body == null || body.get("sourceType") == null
                ? null : body.get("sourceType").toString();
        boolean reset = body != null && Boolean.parseBoolean(String.valueOf(body.get("reset")));
        return ApiResponse.success(
                monitorItemService.generate(sourceType, reset, defaultOperator(operator)));
    }

    // ==================== 三、条目维护 ====================

    /**
     * 分页查询监控条目。
     *
     * <p>GET /api/form/monitor-item/page?sourceType=&amp;status=&amp;tableOwner=&amp;keyword=&amp;pageNum=&amp;pageSize=</p>
     *
     * @param sourceType 来源类型筛选
     * @param status     状态筛选（ENABLED/DISABLED/ALL）
     * @param tableOwner 库筛选
     * @param keyword    关键字（表名/字段名模糊）
     * @param pageNum    页码（从 1 开始）
     * @param pageSize   每页条数（上限 200）
     * @return 分页结果
     */
    @GetMapping("/page")
    public ApiResponse<List<QualityMonitorItem>> pageItems(
            @RequestParam(value = "sourceType", required = false) String sourceType,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "tableOwner", required = false) String tableOwner,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        QualityMonitorItem query = new QualityMonitorItem();
        query.setSourceType(sourceType);
        query.setStatus(status);
        query.setTableOwner(tableOwner);
        query.setKeyword(keyword);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        List<QualityMonitorItem> items = monitorItemService.listItems(query);
        int total = monitorItemService.countItems(query);
        return ApiResponse.page(items, total, pageNum, pageSize);
    }

    /**
     * 条目概览：按来源分组的条目数与启用数。
     *
     * <p>GET /api/form/monitor-item/summary</p>
     *
     * @return 概览数据
     */
    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        return ApiResponse.success(monitorItemService.summary());
    }

    /**
     * 启用/停用监控条目。
     *
     * <p>PUT /api/form/monitor-item/{id}/status?status=ENABLED|DISABLED</p>
     *
     * @param id       条目 ID
     * @param status   目标状态
     * @param operator 操作人（请求头 X-User-Id）
     * @return 操作结果
     */
    @PutMapping("/{id}/status")
    public ApiResponse<?> updateStatus(
            @PathVariable("id") Long id,
            @RequestParam("status") String status,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        monitorItemService.updateStatus(id, status, defaultOperator(operator));
        return ApiResponse.success(true, "状态已更新为 " + status);
    }

    /**
     * 删除监控条目。
     *
     * <p>DELETE /api/form/monitor-item/{id}</p>
     *
     * @param id 条目 ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteItem(@PathVariable("id") Long id) {
        monitorItemService.deleteItem(id);
        return ApiResponse.success(true, "条目已删除");
    }

    /** 操作人兜底 */
    private String defaultOperator(String operator) {
        return (operator == null || operator.trim().isEmpty()) ? "SYSTEM" : operator.trim();
    }
}
