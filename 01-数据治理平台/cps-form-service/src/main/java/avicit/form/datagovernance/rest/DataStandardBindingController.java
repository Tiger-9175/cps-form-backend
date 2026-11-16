package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.StandardBindRequest;
import avicit.form.datagovernance.dto.StandardCompliantUpdateRequest;
import avicit.form.datagovernance.service.DataStandardBindingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * 数据标准绑定控制器
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@RestController
@RequestMapping("/api/form")
public class DataStandardBindingController {

    private static final Logger log = LoggerFactory.getLogger(DataStandardBindingController.class);

    @Autowired
    private DataStandardBindingService bindingService;

    /**
     * 分页查询绑定关系
     */
    @GetMapping("/standard-binding/list")
    public ApiResponse<PageResult<Map<String, Object>>> getBindingList(
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Long catalogId,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) Integer isCompliant,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        log.debug("GET /api/form/standard-binding/list");
        Map<String, Object> query = new java.util.HashMap<>();
        query.put("itemId", itemId);
        query.put("catalogId", catalogId);
        query.put("tableName", tableName);
        query.put("isCompliant", isCompliant);
        query.put("pageNum", pageNum);
        query.put("pageSize", pageSize);
        PageResult<Map<String, Object>> result = bindingService.getBindingPage(query);
        return ApiResponse.success(result);
    }

    /**
     * 查询标准条目的绑定列表
     */
    @GetMapping("/standard-binding/item/{itemId}")
    public ApiResponse<List<Map<String, Object>>> getBindingsByItemId(@PathVariable Long itemId) {
        log.debug("GET /api/form/standard-binding/item/{}", itemId);
        List<Map<String, Object>> bindings = bindingService.getBindingsByItemId(itemId);
        return ApiResponse.success(bindings);
    }

    /**
     * [锚点联动] 按锚点反向查询已绑定的数据标准。
     * GET /api/form/standard-binding/by-anchor?tableName=xx&columnName=xx&tablespaceName=xx
     */
    @GetMapping("/standard-binding/by-anchor")
    public ApiResponse<List<Map<String, Object>>> getStandardsByAnchor(
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam(required = false) String tablespaceName) {
        log.info("GET /api/form/standard-binding/by-anchor?tableName={}&columnName={}&tablespaceName={}",
                tableName, columnName, tablespaceName);
        List<Map<String, Object>> bindings = bindingService.getStandardsByAnchor(tableName, columnName, tablespaceName);
        return ApiResponse.success(bindings);
    }

    /**
     * [统一锚点] 按字段反查「全部类型」的锚点（标准 / 数据元 / 术语）。
     *
     * <p>M1 统一绑定模型：三类标准资产共用一张绑定表，用 BIND_TYPE 区分，
     * 一次请求即可拿到某字段上挂的所有标准资产，避免前端分别调三个模块。</p>
     *
     * <p>GET /api/form/standard-binding/anchors?tableName=xx&columnName=xx&tablespaceName=xx</p>
     *
     * @param tableName      表名（必填）
     * @param columnName     字段名（必填）
     * @param tablespaceName 表空间（可选）
     * @return 锚点列表（含 BIND_TYPE / ANCHOR_CODE / ANCHOR_NAME / IS_COMPLIANT）
     */
    @GetMapping("/standard-binding/anchors")
    public ApiResponse<List<Map<String, Object>>> getAllAnchorsByField(
            @RequestParam String tableName,
            @RequestParam String columnName,
            @RequestParam(required = false) String tablespaceName) {
        log.info("GET /api/form/standard-binding/anchors?tableName={}&columnName={}",
                tableName, columnName);
        try {
            List<Map<String, Object>> anchors =
                    bindingService.getAllAnchorsByField(tableName, columnName, tablespaceName);
            return ApiResponse.success(anchors);
        } catch (Exception e) {
            log.error("锚点全类型反查失败: {}", e.getMessage(), e);
            return ApiResponse.fail("锚点查询失败：" + e.getMessage());
        }
    }

    /**
     * 按术语反查已映射的字段（术语页「字段映射」tab）。
     *
     * <p>GET /api/form/standard-binding/term/{termId}/fields</p>
     *
     * @param termId 术语ID
     * @return 映射列表（ID / TABLE_NAME / COLUMN_NAME / TABLESPACE_NAME）
     */
    @GetMapping("/standard-binding/term/{termId}/fields")
    public ApiResponse<List<Map<String, Object>>> getFieldsByTermId(@PathVariable Long termId) {
        log.debug("GET /api/form/standard-binding/term/{}/fields", termId);
        return ApiResponse.success(bindingService.getFieldsByTermId(termId));
    }

    /**
     * 按表批量反查锚点，返回「列名 → 锚点列表」的分组结构。
     *
     * <p>供元数据工作台「字段结构」一次渲染整表锚点，避免逐字段请求。</p>
     *
     * <p>GET /api/form/standard-binding/anchors/table?tableName=xx&amp;tablespaceName=xx</p>
     *
     * @param tableName      表名（必填）
     * @param tablespaceName 表空间（可选）
     * @return 列名 → 锚点列表
     */
    /**
     * 落标缺口清单：已挂数据元/术语但没有数据标准的字段。
     *
     * <p>GET /api/form/standard-binding/gaps/no-standard?tableName=xx</p>
     *
     * @param tableName 表名（可选，不传则全库）
     * @return { total, items }
     */
    @GetMapping("/standard-binding/gaps/no-standard")
    public ApiResponse<Map<String, Object>> getGapsWithoutStandard(
            @RequestParam(required = false) String tableName) {
        try {
            List<Map<String, Object>> items = bindingService.getGapsWithoutStandard(tableName);
            Map<String, Object> data = new java.util.LinkedHashMap<>();
            data.put("total", items.size());
            data.put("items", items);
            return ApiResponse.success(data);
        } catch (Exception e) {
            log.error("落标缺口查询失败: {}", e.getMessage(), e);
            return ApiResponse.fail("落标缺口查询失败：" + e.getMessage());
        }
    }

    @GetMapping("/standard-binding/anchors/table")
    public ApiResponse<Map<String, List<Map<String, Object>>>> getAnchorsByTable(
            @RequestParam String tableName,
            @RequestParam(required = false) String tablespaceName) {
        try {
            return ApiResponse.success(bindingService.getAnchorsGroupedByColumn(tableName, tablespaceName));
        } catch (Exception e) {
            log.error("按表取锚点失败: {}", e.getMessage(), e);
            return ApiResponse.fail("按表取锚点失败：" + e.getMessage());
        }
    }

    /**
     * 批量把术语映射到字段（幂等）。
     *
     * <p>POST /api/form/standard-binding/term/bind</p>
     * <p>请求体：{ "termId": 1, "fields": [{ "tableName": "T", "columnName": "C", "tablespaceName": "TS" }] }</p>
     *
     * @param body termId + fields
     * @return { requested, inserted }
     */
    @PostMapping("/standard-binding/term/bind")
    @SuppressWarnings("unchecked")
    public ApiResponse<Map<String, Object>> bindTermFields(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        try {
            Object termIdObj = body == null ? null : body.get("termId");
            Object fieldsObj = body == null ? null : body.get("fields");
            if (termIdObj == null || !(fieldsObj instanceof List)) {
                return ApiResponse.fail("参数不完整：需要 termId 与 fields 数组");
            }
            Long termId = Long.valueOf(String.valueOf(termIdObj));
            List<Map<String, Object>> fields = (List<Map<String, Object>>) fieldsObj;
            int inserted = bindingService.bindTermFields(termId, fields);
            result.put("requested", fields.size());
            result.put("inserted", inserted);
            log.info("POST /api/form/standard-binding/term/bind termId={}, 提交 {} 条, 新增 {} 条",
                    termId, fields.size(), inserted);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("术语字段映射失败: {}", e.getMessage(), e);
            return ApiResponse.fail("术语字段映射失败：" + e.getMessage());
        }
    }

    /**
     * 绑定标准→表/列
     *
     * <p>入参由 Map 替换为 {@link StandardBindRequest}，添加 @Valid 校验。</p>
     */
    @PostMapping("/standard-binding/bind")
    public ApiResponse<String> bind(@RequestBody @Valid StandardBindRequest request) {
        log.info("POST /api/form/standard-binding/bind");
        // 直接调用 Service 的 DTO 重载方法
        bindingService.bind(request);
        return ApiResponse.success("绑定成功");
    }

    /**
     * 批量绑定
     */
    @PostMapping("/standard-binding/batch-bind")
    public ApiResponse<String> batchBind(@RequestBody List<Map<String, Object>> bindList) {
        log.info("POST /api/form/standard-binding/batch-bind, count={}", bindList.size());
        bindingService.batchBind(bindList);
        return ApiResponse.success("批量绑定成功，共" + bindList.size() + "条");
    }

    /**
     * 更新合规状态
     *
     * <p>入参由 Map 替换为 {@link StandardCompliantUpdateRequest}，添加 @Valid 校验。</p>
     */
    @PutMapping("/standard-binding/{id}/compliant")
    public ApiResponse<String> updateCompliant(@PathVariable Long id, @RequestBody @Valid StandardCompliantUpdateRequest request) {
        // isCompliant 未传时默认 0
        Integer isCompliant = request.getIsCompliant() != null ? request.getIsCompliant() : 0;
        String checkResult = request.getCheckResult();
        log.info("PUT /api/form/standard-binding/{}/compliant -> {}", id, isCompliant);
        bindingService.updateCompliant(id, isCompliant, checkResult);
        return ApiResponse.success("合规状态更新成功");
    }

    /**
     * 删除绑定
     */
    @DeleteMapping("/standard-binding/{id}")
    public ApiResponse<String> deleteBinding(@PathVariable Long id) {
        log.info("DELETE /api/form/standard-binding/{}", id);
        bindingService.deleteBinding(id);
        return ApiResponse.success("绑定删除成功");
    }

    /**
     * 合规统计
     */
    @GetMapping("/standard-binding/stats/compliance")
    public ApiResponse<List<Map<String, Object>>> complianceStats() {
        log.debug("GET /api/form/standard-binding/stats/compliance");
        List<Map<String, Object>> stats = bindingService.complianceStats();
        return ApiResponse.success(stats);
    }

    /**
     * 按目录ID统计合规
     */
    @GetMapping("/standard-binding/stats/compliance/catalog/{catalogId}")
    public ApiResponse<List<Map<String, Object>>> complianceStatsByCatalog(@PathVariable Long catalogId) {
        log.debug("GET /api/form/standard-binding/stats/compliance/catalog/{}", catalogId);
        List<Map<String, Object>> stats = bindingService.complianceStatsByCatalog(catalogId);
        return ApiResponse.success(stats);
    }

    /**
     * 获取表/列列表（含绑定状态，供绑定页面使用）
     *
     * <p>GET /api/form/tables/list</p>
     *
     * <p>注意：底层 SQL 带 ROWNUM&lt;=50 截断，最多返回 50 张表。
     * 数据标准绑定的「按表管理」请改用 {@code GET /tables/page}（筛选 + 分页，覆盖全部 685 张表）。</p>
     */
    @GetMapping("/tables/list")
    public ApiResponse<List<Map<String, Object>>> getTablesList(
            @RequestParam(required = false) Long catalogId) {
        log.debug("GET /api/form/tables/list, catalogId={}", catalogId);
        return ApiResponse.success(bindingService.getTablesListWithBindings(catalogId));
    }

    /**
     * 按表空间 / 关键字筛选 + 分页获取表/列列表（含绑定状态）—— 2026-09-12 新增
     *
     * <p>GET /api/form/tables/page?catalogId=&amp;tablespace=&amp;keyword=&amp;pageNum=1&amp;pageSize=10</p>
     *
     * <p>替代原「按表管理」复用 /tables/list（ROWNUM&lt;=50，CPS_MDS 的 329 张表不可见）的问题。</p>
     */
    @GetMapping("/tables/page")
    public ApiResponse<Map<String, Object>> getTablesPage(
            @RequestParam(required = false) Long catalogId,
            @RequestParam(required = false) String tablespace,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(defaultValue = "true") boolean withColumns) {
        log.debug("GET /api/form/tables/page, catalogId={}, tablespace={}, keyword={}, pageNum={}, pageSize={}, withColumns={}",
                catalogId, tablespace, keyword, pageNum, pageSize, withColumns);
        return ApiResponse.success(bindingService.getTablesPageWithBindings(
                catalogId,
                tablespace == null || tablespace.trim().isEmpty() ? null : tablespace.trim(),
                keyword == null || keyword.trim().isEmpty() ? null : keyword.trim(),
                pageNum, pageSize, withColumns));
    }

    /**
     * 查询单张表的全量列（含绑定状态）—— 2026-09-12 新增
     *
     * <p>GET /api/form/tables/columns?tablespace=&amp;tableName=</p>
     *
     * <p>供「新建绑定」弹窗选定表后加载字段，避免为下拉列表的每张表都跑一次列查询。</p>
     */
    @GetMapping("/tables/columns")
    public ApiResponse<List<Map<String, Object>>> getTableColumns(
            @RequestParam(required = false) String tablespace,
            @RequestParam String tableName) {
        log.debug("GET /api/form/tables/columns, tablespace={}, tableName={}", tablespace, tableName);
        return ApiResponse.success(bindingService.getTableColumnsWithBindings(
                tablespace == null || tablespace.trim().isEmpty() ? null : tablespace.trim(),
                tableName));
    }

    /**
     * 治理边界内的表空间清单（去重、升序）—— 2026-09-12 新增
     *
     * <p>GET /api/form/tables/tablespaces</p>
     */
    @GetMapping("/tables/tablespaces")
    public ApiResponse<List<String>> getTablespaces() {
        log.debug("GET /api/form/tables/tablespaces");
        return ApiResponse.success(bindingService.getTablespaceList());
    }
}
