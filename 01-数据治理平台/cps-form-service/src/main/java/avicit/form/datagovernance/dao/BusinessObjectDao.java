package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.BusinessObject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 业务对象数据访问接口 (BUSINESS_OBJECT)
 *
 * <p>资产目录的核心 DAO，描述可治理的业务数据对象（如"客户主数据"、"订单事实表"等）。
 * 支持按业务域查询、动态条件检索、分页查询及基本的增删改操作。</p>
 *
 * <p><b>风格说明</b>：采用旧式 Dao 风格，自定义方法，标量参数使用 {@link Param} 注解，
 * Map 参数直接传递（便于 selectKey 回写主键），与项目现有 BusinessDomainDao 保持一致。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface BusinessObjectDao {

    /**
     * 查询所有业务对象
     * @return 业务对象列表
     */
    List<BusinessObject> findAll();

    /**
     * 根据ID查询业务对象详情
     * @param id 业务对象ID
     * @return 业务对象信息
     */
    BusinessObject findById(@Param("id") Long id);

    /**
     * 根据业务域ID查询业务对象列表
     * @param domainId 业务域ID
     * @return 业务对象列表
     */
    List<BusinessObject> findByDomainId(@Param("domainId") Long domainId);

    /**
     * 根据动态条件查询业务对象列表（不分页）
     * @param condition 条件 map（支持 businessName/businessCode/assetLevel/status/businessDomainId 等键）
     * @return 业务对象列表
     */
    List<BusinessObject> findByCondition(@Param("condition") Map<String, Object> condition);

    /**
     * 新增业务对象
     * @param params 业务对象参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 更新业务对象（仅更新非空字段）
     * @param params 业务对象参数 map，必须包含 id
     */
    void update(Map<String, Object> params);

    /**
     * 根据ID删除业务对象
     * @param id 业务对象ID
     */
    void deleteById(@Param("id") Long id);

    /**
     * 分页查询业务对象
     * @param offset 偏移量（null 时不分页）
     * @param pageSize 每页条数
     * @param condition 条件 map
     * @return 业务对象分页列表
     */
    List<BusinessObject> selectPage(@Param("offset") Integer offset,
                                    @Param("pageSize") Integer pageSize,
                                    @Param("condition") Map<String, Object> condition);

    /**
     * 统计符合条件的业务对象总数
     * @param condition 条件 map
     * @return 总记录数
     */
    int selectCount(@Param("condition") Map<String, Object> condition);

    /**
     * 统一资产搜索（分页）：名称/编码/定义/场景/标签名/关联表名多字段匹配
     *
     * @param keyword    关键词（可为空，空则仅按其它条件过滤）
     * @param domainId   业务域ID（可选）
     * @param assetLevel 资产等级（可选）
     * @param status     发布状态（可选）
     * @param offset     偏移量（可选，null 表示不分页）
     * @param pageSize   每页条数
     * @return 业务对象列表（按访问量降序）
     */
    List<BusinessObject> searchAssets(@Param("keyword") String keyword,
                                      @Param("domainId") Long domainId,
                                      @Param("assetLevel") String assetLevel,
                                      @Param("status") String status,
                                      @Param("offset") Integer offset,
                                      @Param("pageSize") Integer pageSize);

    /**
     * 统一资产搜索计数（与 searchAssets 条件一致）
     */
    int countSearchAssets(@Param("keyword") String keyword,
                          @Param("domainId") Long domainId,
                          @Param("assetLevel") String assetLevel,
                          @Param("status") String status);

    /**
     * 业务对象统计（总数 / 已发布 / 各分级 / 已认领）
     *
     * <p>供「资产目录」「资产盘点」页的统计卡片使用，替代前端 mock 统计。</p>
     *
     * @return 单行统计结果：totalCount / publishedCount / coreCount / importantCount / normalCount / claimedCount
     */
    Map<String, Object> countStats();

    /**
     * 按表元数据ID同步资产等级到对应业务对象（消除表级/对象级两套等级不一致）。
     *
     * <p>链路：DG_TABLE_BUSINESS_META.ID → TABLE_NAME → DG_BUSINESS_OBJECT_TABLE
     * → BUSINESS_OBJECT_ID → DG_BUSINESS_OBJECT.ASSET_LEVEL。</p>
     *
     * @param ids        表元数据主键列表（非空）
     * @param assetLevel 目标等级（大写 CORE/IMPORTANT/NORMAL）
     * @return 受影响业务对象行数
     */
    int updateAssetLevelByTableMetaIds(@Param("ids") List<Long> ids,
                                       @Param("assetLevel") String assetLevel);

    /**
     * 按业务编码（= 物理表名）查业务对象（P0 同步幂等判断）。
     *
     * @param businessCode 业务编码
     * @return 业务对象；不存在返回 null
     */
    BusinessObject findByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 取需要同步资产对象的表元数据（P0）。
     *
     * @return TABLE_NAME / TABLE_ALIAS / DOMAIN_ID / DESCRIPTION / ASSET_LEVEL
     */
    List<Map<String, Object>> findMetaForAssetSync();

    /**
     * 按表名同步业务域到资产对象（域变更双写，2026-11-13）。
     *
     * <p>背景：三处展示同一份"数据架构"归属——元数据工作台标签、
     * 配置与字典的「关联数据资产」、资产总览/资产目录的业务域列。
     * 前两者读 {@code DG_TABLE_BUSINESS_META.DOMAIN_ID}，后者读
     * {@code DG_BUSINESS_OBJECT.BUSINESS_DOMAIN_ID}。若只在元数据侧改域
     * （移出域 / 换域），资产侧不跟着变，就会出现"只有资产总览不联动"。</p>
     *
     * @param tableName 物理表名
     * @param domainId  目标业务域 ID（null 表示移出域）
     * @return 受影响行数
     */
    int syncDomainByBusinessCode(@Param("tableName") String tableName,
                                 @Param("domainId") Long domainId);
}
