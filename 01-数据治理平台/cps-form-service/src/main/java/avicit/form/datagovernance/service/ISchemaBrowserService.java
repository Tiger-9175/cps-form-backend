package avicit.form.datagovernance.service;

import java.util.List;
import java.util.Map;

public interface ISchemaBrowserService {

    List<String> getTablespaceList();

    /**
     * 获取平台纳入治理的 schema/Owner 集合。
     * 边界：OWNER LIKE 'CPS%' OR OWNER IN ('LCQD','DATAGOV')，
     * 且排除平台保留前缀（TABLE_NAME NOT LIKE 'DG\_%' / 'RS\_%'），
     * 用于字段血缘等自动采集默认扫描范围。
     *
     * @return 治理 schema 名列表
     */
    List<String> getGovernedOwners();

    List<String> getTablesListByTablespace(String tablespace);

    List<Map<String, Object>> getAllTablesWithTablespace();

    List<Map<String, Object>> getColumnDetails(String tableName, String tablespace);

    /**
     * 批量获取全库字段并按表分组（替代前端 N+1 循环调用 getColumnDetails）。
     *
     * <p>复用 {@code QualityCheckDao#getAllColumnsWithTableInfo} 一次查询 Oracle
     * 数据字典（ALL_TAB_COLUMNS + ALL_TABLES + ALL_COL_COMMENTS），按表分组返回。
     * 注意：仅返回字段基本信息（类型/长度/可空/注释），不含 PK/FK 标注，
     * 适用于首屏批量预加载场景；单表详情（含主外键标注）仍走 getColumnDetails。</p>
     *
     * @param tablespace 表空间，空/null 表示全部治理范围内表空间
     * @return 每项包含 tableName / tablespace / columns(字段数组)
     */
    List<Map<String, Object>> getAllColumnsGroupedByTable(String tablespace);

    /**
     * 批量获取治理范围内每张表的轻量摘要（主键列/外键数/字段数），不含逐列明细。
     *
     * <p>用于元数据工作区首屏树节点的主外键标记与字段总数统计，
     * 替代 getAllColumnsGroupedByTable 的全库字段明细预加载（后者在万表规模下
     * 会触发 20 万列硬上限与长耗时）。字段详情仍在选中表时按需走 getColumnDetails。</p>
     *
     * @param tablespace 表空间，空/null 表示全部治理范围内表空间
     * @return 每项包含 tableName / tablespace / pkColumn / fkCount / columnCount
     */
    List<Map<String, Object>> getTableSummaries(String tablespace);

    List<Map<String, Object>> getTableNamesByTablespace(String tablespace);

    List<Map<String, Object>> getColumnNamesByTable(String tableName, String tablespace);

    List<Map<String, Object>> searchTablesByKeyword(String keyword, String tablespace);

    List<Map<String, Object>> getSchemaTree(String keyword);

    List<Map<String, Object>> getColumnList(String tableName, String tablespace);

    List<Map<String, Object>> getIndexList(String tableName);

    /**
     * 获取全量字段锚点（物理字段身份唯一事实来源）。
     *
     * <p>返回扁平列表，每项包含 anchorKey / tableName / tablespace / columnName /
     * dataType / dataLength / comment，供逻辑建模字段锚点下拉及其它下游模块
     * （术语映射、数据元映射、数据标准落标）共用同一套字段身份键。</p>
     *
     * @return 字段锚点列表
     */
    List<Map<String, Object>> getAllFieldAnchors();
}
