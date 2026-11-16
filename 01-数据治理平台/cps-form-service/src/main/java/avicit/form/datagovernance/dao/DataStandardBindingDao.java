package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 数据标准绑定 DAO
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Mapper
public interface DataStandardBindingDao {

    /**
     * 按标准条目ID查询绑定列表
     */
    List<Map<String, Object>> selectByItemId(@Param("itemId") Long itemId);

    /**
     * 分页查询
     */
    List<Map<String, Object>> selectByPage(@Param("itemId") Long itemId,
                                            @Param("catalogId") Long catalogId,
                                            @Param("tableName") String tableName,
                                            @Param("isCompliant") Integer isCompliant,
                                            @Param("offset") int offset,
                                            @Param("limit") int limit);

    /**
     * 统计数量
     */
    int countByPage(@Param("itemId") Long itemId,
                    @Param("catalogId") Long catalogId,
                    @Param("tableName") String tableName,
                    @Param("isCompliant") Integer isCompliant);

    /**
     * 按ID查询
     */
    Map<String, Object> selectById(@Param("id") Long id);

    /**
     * 新增
     */
    int insert(Map<String, Object> param);

    /**
     * 更新合规状态
     */
    int updateCompliant(@Param("id") Long id,
                         @Param("isCompliant") Integer isCompliant,
                         @Param("checkResult") String checkResult);

    /**
     * 删除
     */
    int delete(@Param("id") Long id);

    /**
     * 按条目ID批量删除
     */
    int deleteByItemId(@Param("itemId") Long itemId);

    /**
     * 查询所有绑定记录
     */
    List<Map<String, Object>> selectAll();

    /**
     * 按目录查询所有绑定记录（JOIN DG_DATA_STANDARD_ITEM，过滤 CATALOG_ID）
     */
    List<Map<String, Object>> selectAllByCatalog(@Param("catalogId") Long catalogId);

    /**
     * [锚点联动] 按锚点（表名+列名+可选表空间）反向查询已绑定的数据标准。
     * JOIN DG_DATA_STANDARD_ITEM 返回标准定义，供逻辑建模页锚点联动展示。
     */
    List<Map<String, Object>> findBindingsByAnchor(@Param("tableName") String tableName,
                                                   @Param("columnName") String columnName,
                                                   @Param("tablespaceName") String tablespaceName);

    /**
     * 合规统计
     */
    List<Map<String, Object>> complianceStats();

    /**
     * 按目录ID统计合规
     */
    List<Map<String, Object>> complianceStatsByCatalog(@Param("catalogId") Long catalogId);

    // ======================== [GovernanceScore] 评分专用统计 ========================

    /**
     * [GovernanceScore] 统计指定表列表中存在标准绑定的表数量（去重）。
     * TABLE: DATA_STANDARD_BINDING
     * @param tables 表名列表
     * @return 已绑定的表数量
     */
    int countTablesWithActiveBinding(@Param("tables") List<String> tables);

    /**
     * [GovernanceScore] 统计指定表列表中合规的绑定数量。IS_COMPLIANT = 1。
     * @param tables 表名列表
     * @return 合规绑定数
     */
    int countCompliantBindingsByTables(@Param("tables") List<String> tables);

    /**
     * [GovernanceScore] 统计指定表列表中所有绑定总数。
     * @param tables 表名列表
     * @return 绑定总数
     */
    int countTotalBindingsByTables(@Param("tables") List<String> tables);

    // ======================== [Phase2] 标准落标检查引擎 ========================

    /**
     * [Phase2] 查询待合规检查的绑定记录（IS_COMPLIANT IS NULL 或 CHECK_TIME IS NULL）。
     * JOIN DG_DATA_STANDARD_ITEM 获取标准定义，用于后续 SQL 级落标检查。
     * @param tables 表名列表
     * @return [{ID, ITEM_ID, TABLE_NAME, COLUMN_NAME, VALUE_TYPE, STANDARD_VALUE,
     *           MIN_VALUE, MAX_VALUE, ENUM_VALUES, REGEX_PATTERN, SEVERITY}, ...]
     */
    List<Map<String, Object>> findUncheckedBindings(@Param("tables") List<String> tables);

    /**
     * [Phase2] 批量更新合规检查结果（CASE WHEN 批量 UPDATE）。
     * @param updates [{id, isCompliant, checkResult}, ...]
     * @return 更新行数
     */
    int batchUpdateCompliance(@Param("list") List<Map<String, Object>> updates);

    /**
     * 按字段反查全部类型的锚点（STANDARD / DATA_ELEMENT / TERM）。
     *
     * <p>M1 统一绑定模型：三类标准资产共用 DG_DATA_STANDARD_BINDING，
     * 以 BIND_TYPE 区分，BIND_ITEM_ID 指向各自主表（标准条目/数据元/术语）。</p>
     *
     * @param tableName      表名
     * @param columnName     字段名
     * @param tablespaceName 表空间（可选，不传则跨表空间匹配）
     * @return 锚点列表，含 BIND_TYPE / ANCHOR_CODE / ANCHOR_NAME / IS_COMPLIANT
     */
    List<Map<String, Object>> findAllAnchorsByField(@Param("tableName") String tableName,
                                                    @Param("columnName") String columnName,
                                                    @Param("tablespaceName") String tablespaceName);

    /**
     * 按术语反查已映射的字段（BIND_TYPE='TERM'）。
     *
     * @param termId 术语ID
     * @return 映射列表（ID / TABLE_NAME / COLUMN_NAME / TABLESPACE_NAME / BIND_REASON）
     */
    List<Map<String, Object>> findBindingsByTermId(@Param("termId") Long termId);

    /**
     * 新增术语-字段映射（幂等：同术语+同字段已存在时不插入）。
     *
     * @param termId         术语ID
     * @param tableName      表名
     * @param columnName     字段名
     * @param tablespaceName 表空间（可选）
     * @param bindReason     绑定说明（可选）
     * @return 实际插入行数（0 表示已存在）
     */
    int insertTermBinding(@Param("termId") Long termId,
                          @Param("tableName") String tableName,
                          @Param("columnName") String columnName,
                          @Param("tablespaceName") String tablespaceName,
                          @Param("bindReason") String bindReason);

    /**
     * 按「表」批量反查全部锚点（标准 / 数据元 / 术语）。
     *
     * <p>用于元数据工作台的字段结构表：一次取整表锚点，避免逐字段查询的 N+1。</p>
     *
     * @param tableName      表名
     * @param tablespaceName 表空间（可选）
     * @return 锚点列表（未按字段分组，前端按 COLUMN_NAME 聚合）
     */
    List<Map<String, Object>> findAnchorsByTable(@Param("tableName") String tableName,
                                                 @Param("tablespaceName") String tablespaceName);

    /**
     * 落标缺口：已挂数据元/术语、但没有对应数据标准的字段。
     *
     * @param tableName 表名（可选，不传则全库扫描）
     * @return 缺口列表（TABLE_NAME / COLUMN_NAME / ANCHOR_TYPES / ANCHOR_CNT）
     */
    List<Map<String, Object>> findGapsWithoutStandard(@Param("tableName") String tableName);

    /**
     * 数据元锚点对：所有「数据元 → 表.字段」绑定（P0-2 规则生成依据）。
     *
     * @param tableName 表名（可选）
     * @return 绑定列表（ELEMENT_ID / TABLE_NAME / COLUMN_NAME / TABLESPACE_NAME）
     */
    List<Map<String, Object>> findElementAnchorPairs(@Param("tableName") String tableName);

    /**
     * 按码表编码取有效码值列表（P0-2 值域规则生成依据）。
     *
     * @param dictCode 码表编码（如 REF_ITEM_TYPE）
     * @return 有效码值（STATUS=1），无则返回空列表
     */
    List<String> findReferenceCodesByDictCode(@Param("dictCode") String dictCode);

    /**
     * 该字段是否已声明某检查项的监控条目（P0-2 幂等判断）。
     *
     * @param tableName  表名
     * @param columnName 字段名
     * @param checkItem  检查项（FORMAT / VALUE_RANGE）
     * @return 已存在条目数
     */
    int countMonitorItemByCheckItem(@Param("tableName") String tableName,
                                    @Param("columnName") String columnName,
                                    @Param("checkItem") String checkItem);

    /**
     * 补齐监控条目，使规则能通过检查引擎的「条目驱动」过滤。
     *
     * @param itemCode       条目编码（P0_2:表空间:表:字段:检查项）
     * @param tableName      表名
     * @param columnName     字段名
     * @param tablespaceName 表空间
     * @param checkItem      检查项
     * @return 插入行数
     */
    int insertMonitorItemForCheck(@Param("itemCode") String itemCode,
                                  @Param("tableName") String tableName,
                                  @Param("columnName") String columnName,
                                  @Param("tablespaceName") String tablespaceName,
                                  @Param("checkItem") String checkItem);

    /**
     * 规则覆盖率明细（P0-2 度量出口）。
     *
     * <p>每个「数据元 → 表.字段」锚点一行，含：
     * NEED_TYPE（应生成的规则类型，NULL 表示数据元缺定义无法生成）、
     * RULE_CNT（该字段已有几条派生规则）。</p>
     *
     * @return 覆盖率明细
     */
    List<Map<String, Object>> findAnchorCoverage();
}
