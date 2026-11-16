package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.dto.DataStandardItemCreateRequest;
import avicit.form.datagovernance.dto.DataStandardItemUpdateRequest;
import avicit.form.datagovernance.dto.DataStandardItemVO;
import avicit.form.datagovernance.dto.StandardItemBatchImportRequest;
import avicit.form.datagovernance.dto.StandardItemStatusUpdateRequest;
import avicit.form.datagovernance.entity.DataStandardItem;
import avicit.form.datagovernance.service.IDataStandardItemService;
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
 * 数据标准条目控制器
 *
 * <p>继承 {@link BaseController}，复用通用响应工具方法；
 * 同时保留标准条目特有的业务端点：分页查询、详情、增删改、
 * 状态变更、统计、批量导入等。</p>
 *
 * <p><b>迁移说明</b>：</p>
 * <ul>
 *   <li>P0：原 Controller 直接 @Autowired DataStandardItemService，现改为通过 IService
 *       接口注入并绑定到父类，统一进入 BaseController 体系。</li>
 *   <li>P2-2：分页/详情/列表返回类型由 Map 替换为 {@link DataStandardItemVO}，
 *       Service 层已使用强类型 VO 返回。</li>
 *   <li>P3-3：新增/更新方法入参由 Map 替换为强类型 DTO
 *       ({@link DataStandardItemCreateRequest}/{@link DataStandardItemUpdateRequest})，
 *       添加 @Valid 校验。</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@RestController
@RequestMapping("/api/form")
public class DataStandardItemController extends BaseController<IDataStandardItemService, DataStandardItem> {

    private static final Logger log = LoggerFactory.getLogger(DataStandardItemController.class);

    /** 标准条目 Service（注入后绑定到父类） */
    @Autowired
    private IDataStandardItemService itemService;

    /**
     * 注入 Service 并绑定到父类，使父类通用方法可访问 service 字段
     */
    @Autowired
    public void configure() {
        setService(this.itemService);
    }

    /**
     * 分页查询标准条目
     *
     * <p>GET /api/form/standard-item/list</p>
     */
    @GetMapping("/standard-item/list")
    public ApiResponse<PageResult<DataStandardItemVO>> getItemList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long catalogId,
            @RequestParam(required = false) String standardType,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        log.debug("GET /api/form/standard-item/list");
        Map<String, Object> query = new HashMap<>();
        query.put("keyword", keyword);
        query.put("catalogId", catalogId);
        query.put("standardType", standardType);
        query.put("severity", severity);
        query.put("status", status);
        query.put("pageNum", pageNum);
        query.put("pageSize", pageSize);
        PageResult<DataStandardItemVO> result = itemService.getItemPage(query);
        return ApiResponse.success(result);
    }

    /**
     * 查询条目详情
     *
     * <p>GET /api/form/standard-item/{id}</p>
     */
    @GetMapping("/standard-item/{id}")
    public ApiResponse<DataStandardItemVO> getItemDetail(@PathVariable Long id) {
        log.debug("GET /api/form/standard-item/{}", id);
        DataStandardItemVO item = itemService.getItemDetail(id);
        return ApiResponse.success(item);
    }

    /**
     * 新增标准条目
     *
     * <p>POST /api/form/standard-item</p>
     * <p>P3-3：入参由 Map 替换为 {@link DataStandardItemCreateRequest}，添加 @Valid 校验</p>
     */
    @PostMapping("/standard-item")
    public ApiResponse<String> addItem(@RequestBody @Valid DataStandardItemCreateRequest request) {
        log.info("POST /api/form/standard-item, itemCode={}", request.getItemCode());
        DataStandardItem item = dtoToEntity(request);
        itemService.addItem(item);
        return ApiResponse.success("标准条目创建成功");
    }

    /**
     * 更新标准条目
     *
     * <p>PUT /api/form/standard-item/{id}</p>
     * <p>P3-3：入参由 Map 替换为 {@link DataStandardItemUpdateRequest}，添加 @Valid 校验</p>
     */
    @PutMapping("/standard-item/{id}")
    public ApiResponse<String> updateItem(@PathVariable Long id, @RequestBody @Valid DataStandardItemUpdateRequest request) {
        log.info("PUT /api/form/standard-item/{}", id);
        request.setId(id);
        DataStandardItem item = dtoToEntity(request);
        itemService.updateItem(item);
        return ApiResponse.success("标准条目更新成功");
    }

    /**
     * 更新状态
     *
     * <p>PUT /api/form/standard-item/{id}/status</p>
     * <p>入参由 Map 替换为 {@link StandardItemStatusUpdateRequest}，添加 @Valid 校验</p>
     */
    @PutMapping("/standard-item/{id}/status")
    public ApiResponse<String> updateItemStatus(@PathVariable Long id, @RequestBody @Valid StandardItemStatusUpdateRequest request) {
        String status = request.getStatus();
        log.info("PUT /api/form/standard-item/{}/status -> {}", id, status);
        itemService.updateItemStatus(id, status);
        return ApiResponse.success("状态更新成功");
    }

    /**
     * 删除标准条目
     *
     * <p>DELETE /api/form/standard-item/{id}</p>
     */
    @DeleteMapping("/standard-item/{id}")
    public ApiResponse<String> deleteItem(@PathVariable Long id) {
        log.info("DELETE /api/form/standard-item/{}", id);
        itemService.deleteItem(id);
        return ApiResponse.success("标准条目删除成功");
    }

    /**
     * 按类型统计
     *
     * <p>GET /api/form/standard-item/stats/type</p>
     */
    @GetMapping("/standard-item/stats/type")
    public ApiResponse<List<Map<String, Object>>> countByType() {
        log.debug("GET /api/form/standard-item/stats/type");
        List<Map<String, Object>> stats = itemService.countByType();
        return ApiResponse.success(stats);
    }

    /**
     * 按严重程度统计
     *
     * <p>GET /api/form/standard-item/stats/severity</p>
     */
    @GetMapping("/standard-item/stats/severity")
    public ApiResponse<List<Map<String, Object>>> countBySeverity() {
        log.debug("GET /api/form/standard-item/stats/severity");
        List<Map<String, Object>> stats = itemService.countBySeverity();
        return ApiResponse.success(stats);
    }

    /**
     * 批量导入标准条目（AI 解析后调用）
     *
     * <p>POST /api/form/standard-item/batch-import</p>
     * <p>请求体: { catalogId, items: [{ itemName, standardType, severity, standardValue, description, sourceRef }] }</p>
     * <p>返回: { imported, failed, skipped, catalogName }</p>
     * <p>入参由 Map 替换为 {@link StandardItemBatchImportRequest}，添加 @Valid 校验。</p>
     * <p>规范化整改：直接调用 Service 的 DTO 重载方法，移除 Controller 内的 DTO→Map 转换。</p>
     */
    @PostMapping("/standard-item/batch-import")
    public ApiResponse<Map<String, Object>> batchImportItems(@RequestBody @Valid StandardItemBatchImportRequest request) {
        log.info("POST /api/form/standard-item/batch-import");
        Map<String, Object> result = itemService.batchImportItems(request);
        return ApiResponse.success(result);
    }

    // ======================== 私有工具方法 ========================

    /**
     * 新增 DTO 转 {@link DataStandardItem} 实体
     *
     * <p>仅复制业务字段；id/createTime/updateTime/createBy/updateBy 等审计字段由系统自动填充。</p>
     */
    private DataStandardItem dtoToEntity(DataStandardItemCreateRequest dto) {
        DataStandardItem item = new DataStandardItem();
        item.setCatalogId(dto.getCatalogId());
        item.setItemCode(dto.getItemCode());
        item.setItemName(dto.getItemName());
        item.setStandardType(dto.getStandardType());
        item.setValueType(dto.getValueType());
        item.setStandardValue(dto.getStandardValue());
        item.setMinValue(dto.getMinValue());
        item.setMaxValue(dto.getMaxValue());
        item.setEnumValues(dto.getEnumValues());
        item.setRegexPattern(dto.getRegexPattern());
        item.setSeverity(dto.getSeverity());
        item.setDescription(dto.getDescription());
        item.setExamples(dto.getExamples());
        item.setSourceDocId(dto.getSourceDocId());
        item.setSourceSection(dto.getSourceSection());
        item.setSourceQuote(dto.getSourceQuote());
        item.setStatus(dto.getStatus());
        item.setEffectiveDate(dto.getEffectiveDate());
        item.setExpireDate(dto.getExpireDate());
        item.setVersion(dto.getVersion());
        return item;
    }

    /**
     * 更新 DTO 转 {@link DataStandardItem} 实体
     *
     * <p>复制业务字段及 id（id 由 path 提供）；审计字段由系统自动填充。</p>
     */
    private DataStandardItem dtoToEntity(DataStandardItemUpdateRequest dto) {
        DataStandardItem item = new DataStandardItem();
        item.setId(dto.getId());
        item.setCatalogId(dto.getCatalogId());
        item.setItemCode(dto.getItemCode());
        item.setItemName(dto.getItemName());
        item.setStandardType(dto.getStandardType());
        item.setValueType(dto.getValueType());
        item.setStandardValue(dto.getStandardValue());
        item.setMinValue(dto.getMinValue());
        item.setMaxValue(dto.getMaxValue());
        item.setEnumValues(dto.getEnumValues());
        item.setRegexPattern(dto.getRegexPattern());
        item.setSeverity(dto.getSeverity());
        item.setDescription(dto.getDescription());
        item.setExamples(dto.getExamples());
        item.setSourceDocId(dto.getSourceDocId());
        item.setSourceSection(dto.getSourceSection());
        item.setSourceQuote(dto.getSourceQuote());
        item.setStatus(dto.getStatus());
        item.setEffectiveDate(dto.getEffectiveDate());
        item.setExpireDate(dto.getExpireDate());
        item.setVersion(dto.getVersion());
        return item;
    }
}
