package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AbandonedTableInfo;
import avicit.form.datagovernance.entity.AllColumnsInfo;
import avicit.form.datagovernance.entity.FKConstraintInfo;
import avicit.form.datagovernance.entity.OracleColumnInfo;
import avicit.form.datagovernance.entity.TableInfo;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 质量检查数据访问接口
 * 用于数据库质量检查相关的元数据查询，包括表、字段、外键约束等信息的获取
 *
 * 重要约定：本项目中 schema 参数代表表空间名（tablespace），而非 Oracle 用户名（owner）
 */
@Mapper
public interface QualityCheckDao {

    List<OracleColumnInfo> getTableColumns(@Param("tableName") String tableName, @Param("tablespace") String tablespace);

    List<String> getTablespaces();

    /**
     * 获取平台纳入治理的 schema/Owner（Oracle 用户名）集合。
     * 取值范围来自受控清单 QUALITY_MONITOR_SCOPE（SCOPE_TYPE='SCHEMA' AND ENABLED=1），
     * 新增库只需在该清单登记，无需修改 SQL；
     * 用于字段血缘构建、质量检查等默认扫描多个 schema。
     *
     * @return 治理 schema/Owner 列表
     */
    List<String> getGovernedOwners();

    /**
     * 获取监控条目驱动的检查范围（P1-5）。
     *
     * <p>取值范围为 QUALITY_MONITOR_ITEM 中所有启用（STATUS='ENABLED'）的条目，
     * 按「表空间.表名」去重后返回。这是 {@code scopeType='MONITOR_CONFIG'} 的
     * <b>唯一取数来源</b>——范围不在任务记录里存快照，而在执行期解析，
     * 从而避免 574 张表的 JSON 撑爆 SCOPE_CONFIG(VARCHAR2(2000))，
     * 也保证配置变更即时生效。</p>
     *
     * @return 唯一键列表，格式 {@code TABLESPACE.TABLE_NAME}
     */
    List<String> findEnabledMonitorTables();

    /**
     * 统计监控条目覆盖的表数（去重，供范围预览使用）。
     *
     * @return 覆盖表数
     */
    int countEnabledMonitorTables();

    /**
     * 查询启用监控条目的「检查项声明」，用于让检查引擎按条目声明决定"查什么"（A1）。
     *
     * <p>返回每个条目的目标对象与 {@code CHECK_ITEMS}，由 Service 侧建立索引：
     * 规则执行前先判断该对象是否在条目中声明了对应检查项——<b>没配就不查</b>。</p>
     *
     * @return 列表元素：tablespace / tableName / columnName（表级条目为 null）/ checkItems / scopeLevel
     */
    List<java.util.Map<String, Object>> findMonitorItemCheckItems();

    /**
     * 查询监控条目所绑定数据标准条目的「格式与值域约束」（A2）。
     *
     * <p>取值来源：{@code QUALITY_MONITOR_ITEM.STANDARD_ITEM_ID} → {@code DATA_STANDARD_ITEM}，
     * 返回字段级条目对应的标准约束：{@code VALUE_TYPE / REGEX_PATTERN / MIN_VALUE / MAX_VALUE / ENUM_VALUES}。</p>
     *
     * <p>存在意义：格式（FORMAT）与值域（VALUE_RANGE）检查的<b>依据来自数据标准</b>，
     * 而不是在规则里为每个字段各配一遍——标准是"唯一事实来源"，
     * 规则只提供全局兜底配置。</p>
     *
     * @return 列表元素：tablespace / tableName / columnName / standardName / valueType /
     *         regexPattern / minValue / maxValue / enumValues
     */
    List<java.util.Map<String, Object>> findStandardBoundFields();

    /**
     * 查询每张表最近两个「有值」的表行数快照（A4）。
     *
     * <p>用于量级突变检查：以倒数第二个快照为基准、最新快照为现状，比较行数变化率。
     * 仅取 {@code NUM_ROWS IS NOT NULL} 的记录——历史快照曾因采集缺陷全部为 NULL，
     * 过滤后可自动跳过无基准的表（fail-safe），不会误报。</p>
     *
     * @return 列表元素：tableName / numRows / rnk（1=最新，2=基准）
     */
    List<java.util.Map<String, Object>> findRecentSnapshotPairs();

    /**
     * 查询受控范围内「表名 → 真实 owner」的映射。
     *
     * <p>用于在质量问题上记录表所属库（真实 owner），替代原先误用的当前登录用户。
     * 受控范围取自 QUALITY_MONITOR_SCOPE（SCOPE_TYPE='SCHEMA' AND ENABLED=1）。</p>
     *
     * @return 列表元素：tableName / owner
     */
    List<java.util.Map<String, Object>> getTableOwnerList();

    List<String> getTablesByTablespace(@Param("tablespace") String tablespace);

    List<OracleColumnInfo> getTableColumnsDetail(@Param("tableName") String tableName, @Param("tablespace") String tablespace);

    List<TableInfo> getAllTablesWithTablespace(@Param("tablespace") String tablespace);

    List<TableInfo> getAllTablesWithPKAndFK(@Param("tablespace") String tablespace);

    List<AllColumnsInfo> getAllColumnsWithTableInfo(@Param("tablespace") String tablespace);

    /**
     * 批量获取治理范围内所有表的主键列（用于批量字段标注 isPK）。
     * @param tablespace 表空间，空/null 表示全部
     * @return 每项含 tableName / columnName / tablespace
     */
    List<java.util.Map<String, Object>> getAllPKColumns(@Param("tablespace") String tablespace);

    /**
     * 批量获取治理范围内每张表的字段数（轻量聚合，用于表摘要/字段统计）。
     * @param tablespace 表空间，空/null 表示全部
     * @return 每项含 tableName / columnCount
     */
    List<java.util.Map<String, Object>> getColumnCountByTable(@Param("tablespace") String tablespace);

    /**
     * 批量获取治理范围内每张表的外键数（轻量聚合，用于表摘要 fkCount）。
     * 说明：只查 ALL_CONSTRAINTS 单表按子表 GROUP BY，替代 getFKConstraints 的
     *       ALL_CONS_COLUMNS×2 + ALL_TABLES 四路 JOIN（内网实测 121s）。
     * @param tablespace 表空间，空/null 表示全部
     * @return 每项含 tableName / fkCount
     */
    List<java.util.Map<String, Object>> getFKCountByTable(@Param("tablespace") String tablespace);

    List<FKConstraintInfo> getFKConstraints(@Param("tablespace") String tablespace);

    @DS("lcqd")
    List<FKConstraintInfo> getFKConstraintsByTable(@Param("tableName") String tableName, @Param("tablespace") String tablespace);

    @DS("lcqd")
    List<java.util.Map<String, Object>> getPKConstraints(@Param("tableName") String tableName, @Param("tablespace") String tablespace);

    List<TableInfo> getTableNamesByTablespace(@Param("tablespace") String tablespace);

    List<OracleColumnInfo> getColumnNamesByTable(@Param("tableName") String tableName, @Param("tablespace") String tablespace);

    List<TableInfo> searchTablesByKeyword(@Param("keyword") String keyword, @Param("tablespace") String tablespace);

    List<String> getIndexedColumns(@Param("tablespace") String tablespace);

    List<String> getFKConstraintColumns(@Param("tablespace") String tablespace);

    int countOpenByTable(@Param("tableName") String tableName);

    /**
     * [GovernanceScore] 批量统计指定表列表中状态为 OPEN 的质量问题总数。
     * @param tables 表名列表
     * @return OPEN 状态问题总数
     */
    int countOpenIssuesByTables(@Param("tables") List<String> tables);

    /**
     * [GovernanceScore] 统计指定表列表中有活跃质量检查规则的表数量（去重）。
     * QUERY: QUALITY_CHECK_RULE where rule_status='ACTIVE'
     * @param tables 表名列表
     * @return 已配置活跃规则的表数量
     */
    int countTablesWithActiveQualityRules(@Param("tables") List<String> tables);

    List<AbandonedTableInfo> findAbandonedTables(@Param("tablespace") String tablespace);

    /**
     * [S1] 查询无主键的表（已排除系统表空间）。
     *
     * <p>判定口径：在 {@code ALL_CONSTRAINTS} 中找不到 {@code constraint_type='P'} 的表。
     * 返回 {@code owner / tableName / tablespace}；Java 侧再与「监控条目声明的对象」求交，
     * 保证「没配就不查」的语义不被绕过。</p>
     *
     * @param tablespace 可选：限定表空间（null 表示不限）
     * @return 无主键表清单
     */
    List<java.util.Map<String, Object>> findTablesWithoutPrimaryKey(@Param("tablespace") String tablespace);

    /**
     * [S1] 查询无表注释的表（已排除系统表空间）。
     *
     * <p>判定口径：{@code ALL_TAB_COMMENTS.COMMENTS} 为空或全空白。
     * 仅做表级检查；列级注释缺失因量级过大暂不纳入。</p>
     *
     * @param tablespace 可选：限定表空间（null 表示不限）
     * @return 无注释表清单
     */
    List<java.util.Map<String, Object>> findTablesWithoutComment(@Param("tablespace") String tablespace);
}
