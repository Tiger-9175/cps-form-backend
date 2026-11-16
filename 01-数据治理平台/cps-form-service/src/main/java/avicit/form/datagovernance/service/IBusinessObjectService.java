package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dto.Asset360ViewVO;
import avicit.form.datagovernance.dto.BusinessObjectCreateRequest;
import avicit.form.datagovernance.dto.BusinessObjectResponse;
import avicit.form.datagovernance.dto.BusinessObjectUpdateRequest;
import avicit.form.datagovernance.entity.BusinessObject;

import java.util.Map;

/**
 * 业务对象 Service 接口
 *
 * <p>资产目录核心 Service，定义业务对象（BusinessObject）的 CRUD、详情聚合、
 * 资产 360° 视图及业务端目录分页查询契约。</p>
 *
 * <p>DTO → Entity 的转换在实现层完成；分页查询统一返回 {@link PageResult}。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-31
 */
public interface IBusinessObjectService {

    /**
     * 新增业务对象
     *
     * @param request 新增请求 DTO
     * @return 新建业务对象的详情响应（含主键）
     */
    BusinessObjectResponse create(BusinessObjectCreateRequest request);

    /**
     * 更新业务对象
     *
     * @param id      业务对象主键（来自 path）
     * @param request 更新请求 DTO
     */
    void update(Long id, BusinessObjectUpdateRequest request);

    /**
     * 根据ID删除业务对象
     *
     * @param id 业务对象ID
     * @return 是否删除成功
     */
    boolean delete(Long id);

    /**
     * 获取业务对象详情（聚合标签、映射表、映射API）
     *
     * @param id 业务对象ID
     * @return 详情响应 DTO
     */
    BusinessObjectResponse getDetail(Long id);

    /**
     * 获取资产 360° 视图（聚合基本信息、关联标签、映射表、映射API 等）
     *
     * @param id 业务对象ID
     * @return 资产 360° 视图 VO
     */
    Asset360ViewVO getAsset360(Long id);

    /**
     * 业务端目录分页查询（支持按业务域、分级、标签、关键字检索）
     *
     * @param domainId 业务域ID（可选）
     * @param level    资产分级（可选）
     * @param tagId    标签ID（可选）
     * @param keyword  名称/编码关键字（可选）
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<BusinessObject> catalogQuery(Long domainId, String level, Long tagId,
                                           String keyword, Integer pageNum, Integer pageSize);

    /**
     * 统一资产搜索（P1-4）：名称/编码/定义/适用场景/标签名/关联物理表名多字段匹配
     *
     * @param keyword    关键词
     * @param domainId   业务域ID（可选）
     * @param assetLevel 资产等级（可选）
     * @param status     发布状态（可选）
     * @param pageNum    当前页码
     * @param pageSize   每页条数
     * @return 分页结果（按访问量降序）
     */
    PageResult<BusinessObject> searchAssets(String keyword, Long domainId, String assetLevel,
                                            String status, Integer pageNum, Integer pageSize);

    /**
     * 管理端列表分页查询（支持按关键字、业务域、分级、状态检索）
     *
     * @param keyword    名称/编码关键字（可选）
     * @param domainId   业务域ID（可选）
     * @param assetLevel 资产分级（可选）
     * @param status     资产状态（可选）
     * @param pageNum    当前页码
     * @param pageSize   每页条数
     * @return 分页结果
     */
    PageResult<BusinessObject> list(String keyword, Long domainId, String assetLevel,
                                    String status, Integer pageNum, Integer pageSize);

    /**
     * 业务对象统计概览（资产目录 / 资产盘点的统计卡片）
     *
     * @return totalCount / publishedCount / coreCount / importantCount / normalCount / claimedCount
     */
    Map<String, Object> countStats();

    /**
     * 把「表元数据」同步为「业务对象」（P0，2026-11-13）。
     *
     * <p>背景：`DG_TABLE_BUSINESS_META` 有 616 条已登记的表，而资产目录读的是
     * `DG_BUSINESS_OBJECT`（0 条），两者之间没有自动建档通道，导致资产目录全空。</p>
     *
     * <p>幂等键：`BUSINESS_CODE = TABLE_NAME`。已存在则只更新变化字段，
     * 不覆盖人工维护的负责人、状态、质量分等。</p>
     *
     * @param dryRun true=只统计不写库
     * @return { dryRun, metaTotal, created, updated, skipped, failed }
     */
    Map<String, Object> syncAssetsFromTableMeta(boolean dryRun);
}
