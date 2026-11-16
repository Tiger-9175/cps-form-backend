package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.TableBusinessMeta;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 表业务元数据数据访问接口
 */
@Mapper
public interface TableBusinessMetaDao {

    /**
     * 根据表名查询（含业务域名称）
     */
    TableBusinessMeta findByTableName(@Param("tableName") String tableName);

    /**
     * 根据主键ID查询表元数据详情
     */
    TableBusinessMeta findById(@Param("id") Long id);

    /**
     * 根据业务域ID查询表列表
     */
    List<TableBusinessMeta> findByDomainId(@Param("domainId") Long domainId);

    /**
     * 关键字模糊搜索
     */
    List<TableBusinessMeta> search(@Param("keyword") String keyword);

    /**
     * 全量查询（无分页/ROWNUM，H2 兼容）
     */
    List<TableBusinessMeta> findAll();

    /**
     * 全量计数
     */
    int countAll();

    /**
     * 无过滤条件的分页查询（下推 SQL 分页，替代 findAll + Java subList）。
     *
     * <p>性能优化 2026-10：内网万表规模下，原「取全表再内存分页」会把整表拉进 JVM，
     * 且每次翻页重复拉取。改为 SQL 分页后传输与内存均降为「一页」。</p>
     *
     * <p>SELECT 列与 ORDER BY 与 {@link #findAll()} 保持一致，保证同一接口在不同筛选分支下返回结构一致。</p>
     *
     * @param entity 需设置 offset / limit（沿用本项目既有分页实体约定）
     * @return 当前页数据；ORDER BY t.TABLE_NAME ASC
     */
    List<TableBusinessMeta> findAllPage(TableBusinessMeta entity);

    /**
     * 新增
     */
    void insert(TableBusinessMeta entity);

    /**
     * 更新
     */
    void update(TableBusinessMeta entity);

    /**
     * 删除
     */
    void delete(@Param("id") Long id);

    /**
     * 批量 upsert
     */
    void batchUpsert(@Param("list") List<TableBusinessMeta> list);

    /**
     * 业务域+关键词组合分页查询（含 domainName）
     */
    List<TableBusinessMeta> findByDomainAndKeyword(TableBusinessMeta entity);

    /**
     * 统计业务域+关键词组合查询总数
     */
    int countByDomainAndKeyword(TableBusinessMeta entity);

    /**
     * 按业务域分页查询（含 domainName）
     */
    List<TableBusinessMeta> findByDomainIdPage(TableBusinessMeta entity);

    /**
     * 统计业务域表总数
     */
    int countByDomainId(@Param("domainId") Long domainId);

    /**
     * 关键字分页查询（含 domainName）
     */
    List<TableBusinessMeta> searchPage(TableBusinessMeta entity);

    /**
     * 统计关键字搜索总数
     */
    int countByKeyword(@Param("keyword") String keyword);

    // ======================== [GovernanceScore] 评分专用统计 ========================

    /**
     * [GovernanceScore] 统计指定表列表中业务元数据必填字段完整的表数量。
     * 必填字段：TABLE_ALIAS（非空）、DOMAIN_ID（非空）、OWNER_DEPT（非空）、DESCRIPTION（长度≥10）。
     * TABLE: DG_TABLE_BUSINESS_META
     * @param tables 表名列表
     * @return 元数据完整的表数量
     */
    int countTablesWithCompleteMeta(@Param("tables") List<String> tables);

    /**
     * [GovernanceScore] 查询指定表列表中有 OWNER_DEPT 映射的表数量。
     * @param tables 表名列表
     * @return 有归属组织的表数量
     */
    int countTablesWithOwnerDept(@Param("tables") List<String> tables);

    // ====== V5.0 三套标签体系 ======

    /**
     * 部分更新表标签（只更新 entity 中包含的字段，其他字段不改动）
     */
    void updateLabels(TableBusinessMeta entity);

    /**
     * 批量设置表元数据的资产等级（表级打标口径）
     *
     * @param ids        表元数据主键列表（非空）
     * @param assetLevel 目标等级（CORE/IMPORTANT/NORMAL）
     * @return 受影响行数
     */
    int batchUpdateAssetLevel(@Param("ids") List<Long> ids, @Param("assetLevel") String assetLevel);

    /**
     * 按「表名」批量设置资产等级（业务对象口径的反向同步，2026-11-13）。
     *
     * @param tableNames 物理表名列表（非空）
     * @param assetLevel 目标等级（CORE/IMPORTANT/NORMAL）
     * @return 受影响行数
     */
    int batchUpdateAssetLevelByTableNames(@Param("tableNames") List<String> tableNames,
                                          @Param("assetLevel") String assetLevel);
}
