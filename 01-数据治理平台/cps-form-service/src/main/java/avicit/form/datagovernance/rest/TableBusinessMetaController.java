package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.TableBusinessMetaSaveRequest;
import avicit.form.datagovernance.dto.TableLabelUpdateRequest;
import avicit.form.datagovernance.entity.TableBusinessMeta;
import avicit.form.datagovernance.service.TableBusinessMetaService;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 表业务元数据管理控制器
 *
 * <p><b>迁移说明（P3-4）</b>：createMeta/updateMetaById/save 入参由 Map 替换为
 * {@link TableBusinessMetaSaveRequest}，添加 @Valid 校验。</p>
 *
 * <p><b>规范化整改</b>：Controller 直接调用 Service 的 DTO 重载方法，
 * 移除 Controller 内的 DTO→Map 转换代码及 dtoToMap 私有方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form/table-meta")
public class TableBusinessMetaController {

    @Autowired
    private TableBusinessMetaService tableBusinessMetaService;

    /**
     * 按主键ID获取表元数据详情（RESTful·修复：不再错误委托为 tableName 查询）
     */
    @GetMapping("/{id}")
    public ApiResponse<TableBusinessMeta> getDetailById(@PathVariable Long id) {
        return ApiResponse.success(tableBusinessMetaService.getTableMetaDetailById(id));
    }

    /**
     * RESTful 创建表元数据
     * <p>P3-4：入参由 Map 替换为 {@link TableBusinessMetaSaveRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法（不带 path id），移除内部 save 委托</p>
     */
    @PostMapping("")
    public ApiResponse<?> createMeta(@RequestBody @Valid TableBusinessMetaSaveRequest request) {
        tableBusinessMetaService.saveTableMeta(request);
        return ApiResponse.success("保存成功");
    }

    /**
     * RESTful 更新表元数据
     * <p>P3-4：入参由 Map 替换为 {@link TableBusinessMetaSaveRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法（带 path id），移除内部 save 委托</p>
     */
    @PutMapping("/{id}")
    public ApiResponse<?> updateMetaById(@PathVariable Long id, @RequestBody @Valid TableBusinessMetaSaveRequest request) {
        tableBusinessMetaService.saveTableMeta(id, request);
        return ApiResponse.success("保存成功");
    }

    /**
     * 获取表业务元数据详情（按表名）
     */
    @GetMapping("/detail")
    public ApiResponse<TableBusinessMeta> getDetail(@RequestParam String tableName) {
        return ApiResponse.success(tableBusinessMetaService.getTableMetaDetail(tableName));
    }

    /**
     * 分页查询表业务元数据列表
     */
    @GetMapping("/list")
    public ApiResponse<List<TableBusinessMeta>> getList(
            @RequestParam(required = false) Long domainId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        PageResult<TableBusinessMeta> pageData = tableBusinessMetaService.getTableMetaList(domainId, keyword, pageNum, pageSize);
        // 2026-11-06 修复：原实现把「总页数」当 pageNum 返回、「本页条数」当 pageSize 返回，
        // 导致前端翻页器计算错误（pageNum=总页数、pageSize=本页行数）。
        return ApiResponse.page(pageData.getItems(), (int) pageData.getTotal(), pageData.getPageNum(), pageData.getPageSize());
    }

    /**
     * 批量设置资产等级（表元数据口径）
     * POST /api/form/table-meta/batch-level
     *
     * <p>供「分级打标」页选择「表元数据」口径时批量应用资产等级；
     * 业务对象口径走 {@code POST /asset-classification/batch-apply}。</p>
     *
     * @param body ids（表元数据主键列表）+ assetLevel（CORE/IMPORTANT/NORMAL）
     * @return 受影响行数
     */
    @PostMapping("/batch-level")
    public ApiResponse<?> batchLevel(@RequestBody Map<String, Object> body) {
        Object idsObj = body == null ? null : body.get("ids");
        Object levelObj = body == null ? null : body.get("assetLevel");
        if (!(idsObj instanceof List)) {
            return ApiResponse.fail("ids 必须为数组");
        }
        @SuppressWarnings("unchecked")
        List<Object> rawIds = (List<Object>) idsObj;
        List<Long> ids = new ArrayList<>(rawIds.size());
        for (Object o : rawIds) {
            if (o == null) continue;
            try {
                ids.add(Long.valueOf(String.valueOf(o)));
            } catch (NumberFormatException ignore) {
                // 非法ID跳过
            }
        }
        if (ids.isEmpty()) {
            return ApiResponse.fail("ids 不能为空");
        }
        String assetLevel = levelObj == null ? null : String.valueOf(levelObj);
        int count = tableBusinessMetaService.batchUpdateAssetLevel(ids, assetLevel);
        return ApiResponse.success(count, "批量设置资产等级成功，影响 " + count + " 条");
    }

    /**
     * 保存表业务元数据
     * <p>P3-4：入参由 Map 替换为 {@link TableBusinessMetaSaveRequest}，添加 @Valid 校验</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法，移除 Controller 内的 DTO→Map 转换</p>
     */
    @PostMapping("/save")
    public ApiResponse<?> save(@RequestBody @Valid TableBusinessMetaSaveRequest request) {
        tableBusinessMetaService.saveTableMeta(request);
        return ApiResponse.success("保存成功");
    }

    /**
     * 批量保存表业务元数据
     */
    @PostMapping("/batch-save")
    public ApiResponse<?> batchSave(@RequestBody List<Map<String, Object>> list) {
        tableBusinessMetaService.batchSaveTableMeta(list);
        Map<String, Object> data = new HashMap<>();
        data.put("count", list.size());
        return ApiResponse.success(data, "批量保存成功");
    }

    /**
     * 删除表业务元数据
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        tableBusinessMetaService.deleteTableMeta(id);
        return ApiResponse.success("删除成功");
    }

    // ====== V5.0 三套标签体系：标签回写通道 ======

    /**
     * 获取单张表的所有标签
     * GET /api/form/table-meta/{id}/labels
     */
    @GetMapping("/{id}/labels")
    public ApiResponse<TableBusinessMeta> getLabels(@PathVariable Long id) {
        return ApiResponse.success(tableBusinessMetaService.getTableMetaDetailById(id));
    }

    /**
     * 更新表标签（支持部分更新：只传要更新的标签组，其他标签保持原值）
     * PUT /api/form/table-meta/{id}/labels
     *
     * <p>打标接力链统一回写入口：
     *   资产目录更新资产分类标签、
     *   安全管理更新安全分类分级标签、
     *   业务域管理/建模平台更新业务归属标签。
     * </p>
     */
    @PutMapping("/{id}/labels")
    public ApiResponse<?> updateLabels(
            @PathVariable Long id,
            @RequestBody TableLabelUpdateRequest request) {
        tableBusinessMetaService.updateLabels(id, request);
        return ApiResponse.success("标签更新成功");
    }
}
