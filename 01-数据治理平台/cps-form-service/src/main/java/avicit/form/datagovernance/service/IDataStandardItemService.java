package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.dto.DataStandardItemVO;
import avicit.form.datagovernance.dto.StandardItemBatchImportRequest;
import avicit.form.datagovernance.entity.DataStandardItem;

import java.util.List;
import java.util.Map;

/**
 * 数据标准条目 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约；
 * 同时声明标准条目模块自定义的业务方法，包括分页查询、详情、增删改、
 * 状态变更、统计、批量导入等。</p>
 *
 * <p><b>P2-2 整改说明</b>：原方法签名返回 {@code Map<String, Object>}，
 * 已替换为强类型 {@link DataStandardItemVO}；addItem/updateItem 入参由 Map 替换为
 * {@link DataStandardItem}。countByType/countBySeverity/countByCatalog 为聚合统计，
 * 保留 Map 返回。batchImportItems 入参仍保留 Map（含 items 数组，结构复杂）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IDataStandardItemService extends IService<DataStandardItem> {

    /**
     * 分页查询标准条目
     *
     * @param pageQuery 查询参数（keyword/catalogId/standardType/severity/status/pageNum/pageSize）
     * @return 分页结果（VO 列表，含 catalogName）
     */
    PageResult<DataStandardItemVO> getItemPage(Map<String, Object> pageQuery);

    /**
     * 查询条目详情
     *
     * @param id 条目 ID
     * @return 条目详情（VO，含目录名称）
     */
    DataStandardItemVO getItemDetail(Long id);

    /**
     * 按编码查询
     *
     * @param itemCode 条目编码
     * @return 条目详情
     */
    DataStandardItemVO getItemByCode(String itemCode);

    /**
     * 按目录 ID 查询条目列表
     *
     * @param catalogId 目录 ID
     * @return 条目列表（VO，含目录名称）
     */
    List<DataStandardItemVO> getItemsByCatalogId(Long catalogId);

    /**
     * 新增标准条目
     *
     * @param item 条目实体
     */
    void addItem(DataStandardItem item);

    /**
     * 更新标准条目
     *
     * @param item 条目实体（含 id）
     */
    void updateItem(DataStandardItem item);

    /**
     * 更新条目状态
     *
     * @param id 条目 ID
     * @param status 新状态（DRAFT/ACTIVE/DEPRECATED）
     */
    void updateItemStatus(Long id, String status);

    /**
     * 删除标准条目
     *
     * @param id 条目 ID
     */
    void deleteItem(Long id);

    /**
     * 按类型统计
     *
     * @return 统计列表（每项含 standardType 和 count）
     */
    List<Map<String, Object>> countByType();

    /**
     * 按严重程度统计
     *
     * @return 统计列表（每项含 severity 和 count）
     */
    List<Map<String, Object>> countBySeverity();

    /**
     * 按目录统计
     *
     * @return 统计列表（每项含 catalogId/catalogName 和 count）
     */
    List<Map<String, Object>> countByCatalog();

    /**
     * 批量导入标准条目（AI 解析后批量写入）
     *
     * @param importData 包含 catalogId 和 items 数组
     * @return 导入结果（imported/failed/skipped/catalogName）
     */
    Map<String, Object> batchImportItems(Map<String, Object> importData);

    /**
     * 批量导入标准条目（DTO 入参重载）
     * <p>将 DTO 转 Map 后委托给 {@link #batchImportItems(Map)}，保留原 Map 方法以兼容旧调用。</p>
     *
     * @param request 批量导入请求 DTO（catalogId + items）
     * @return 导入结果（imported/failed/skipped/catalogName）
     */
    Map<String, Object> batchImportItems(StandardItemBatchImportRequest request);
}
