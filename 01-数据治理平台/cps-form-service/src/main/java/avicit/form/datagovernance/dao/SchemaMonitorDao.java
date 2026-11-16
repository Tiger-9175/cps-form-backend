package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ChangeLog;
import avicit.form.datagovernance.entity.IssueDistribution;
import avicit.form.datagovernance.entity.QualityIssue;
import avicit.form.datagovernance.entity.RelationCoverage;
import avicit.form.datagovernance.entity.SubStat;
import avicit.form.datagovernance.entity.TableInfo;
import avicit.form.datagovernance.entity.TableSchemaSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Schema监控数据访问接口
 * 用于数据库Schema变更监控、质量问题管理、统计分析等功能
 *
 * <p><b>P2-3 整改说明</b>：所有 Map 参数已替换为强类型 Entity，
 * Entity 同时作为持久化对象和查询参数载体（含分页/关键字等动态 SQL 字段）。</p>
 */
@Mapper
public interface SchemaMonitorDao {

    // ======================== 快照管理（Entity 参数/返回） ========================
    /**
     * 获取所有未删除的表结构快照
     *
     * @return 快照列表（Entity 形式，P2-3 整改）
     */
    List<TableSchemaSnapshot> getActiveSnapshots();
    void markSnapshotDeleted(TableSchemaSnapshot entity);
    void batchInsertSnapshot(@Param("list") List<TableSchemaSnapshot> list);
    void batchMarkSnapshotDeleted(@Param("ids") List<Long> ids);

    // ======================== 变更日志（Entity 参数） ========================
    void insertChangeLog(ChangeLog entity);
    void batchInsertChangeLogs(@Param("list") List<ChangeLog> list);
    List<ChangeLog> getChangeLogs(ChangeLog entity);
    ChangeLog getChangeLogById(@Param("id") Long id);
    List<ChangeLog> getChangeLogsByPage(ChangeLog entity);
    List<ChangeLog> getChangeLogsBySubscribedTables(ChangeLog entity);
    int countChangeLogs(ChangeLog entity);

    // ======================== 变更操作（Entity 参数） ========================
    void confirmChange(ChangeLog entity);
    void rejectChange(ChangeLog entity);
    void cancelObjection(ChangeLog entity);
    void batchConfirmChanges(@Param("ids") List<Long> ids);
    void batchRejectChanges(@Param("ids") List<Long> ids, @Param("remark") String remark);

    // ======================== 质量问题（Entity 参数） ========================
    List<QualityIssue> findAllIssues();
    List<QualityIssue> findIssuesByStatus(String status);
    QualityIssue findIssueById(Long id);
    List<QualityIssue> getQualityIssuesByPage(QualityIssue entity);
    int countIssues(QualityIssue entity);
    void resolveIssue(QualityIssue entity);
    void batchResolveIssues(@Param("ids") List<Long> ids, @Param("status") String status);
    /**
     * 批量插入本次检查发现的问题。
     *
     * @param list 去重后的问题列表
     * @param taskId 本次检查任务 ID（写入 FIRST_TASK_ID / LAST_TASK_ID；无任务上下文时传 null）
     */
    void batchInsertQualityIssues(@Param("list") List<QualityIssue> list, @Param("taskId") Long taskId);

    /**
     * 命中刷新（方案A，2026-09-12）：把本次检查命中的「已存在问题」标注为被本任务命中。
     *
     * <p>幂等守卫（NOT EXISTS）使已存在的问题走不到 INSERT，故需单独刷新：
     * {@code LAST_TASK_ID = taskId}、{@code HIT_COUNT + 1}；
     * {@code FIRST_TASK_ID} <b>不在此更新</b> —— 它只在 INSERT 时写入，
     * 否则历史遗留问题会被隐式认领为"本任务首次发现"，导致「本次新增」统计虚高。</p>
     *
     * <p>★ 必须在 {@link #batchInsertQualityIssues(List, Long)} <b>之前</b>调用 ——
     * 否则本次新插入的行会被再计一次命中。</p>
     *
     * @param list 本次检查命中的问题列表
     * @param taskId 本次检查任务 ID
     * @return 受影响行数
     */
    int markIssuesHitByTask(@Param("list") List<QualityIssue> list, @Param("taskId") Long taskId);

    /**
     * 问题复现重开：把本次检查再次发现、且已处于终态（已闭环/已忽略/误报/接受风险）的
     * 同一问题对象重新打开为 OPEN，使其重新纳入整改流程。
     *
     * <p>须在 {@link #batchInsertQualityIssues(List, Long)} 之前调用。进行中的状态
     * （已定级/已派单/整改中/待复检）不受影响，以保留整改进度与责任人分派。</p>
     *
     * @param list 本次检查发现的问题列表
     * @return 受影响行数
     */
    int reopenRecurredIssues(@Param("list") List<QualityIssue> list);

    // ======================== 统计图表（实体类型） ========================
    List<SubStat> getChangeSubStats();
    List<SubStat> getIssueSubStats();
    List<SubStat> getMissingFKSubStats(@Param("tablespace") String tablespace);
    List<SubStat> getOrphanTableSubStats(@Param("tablespace") String tablespace);
    // getChangeTrend() 已于 2026-09-01 随变更管理模块取消而下线（前端无消费者）
    List<IssueDistribution> getIssueDistribution();
    RelationCoverage getRelationCoverage();
    List<TableInfo> getMissingFKTables(@Param("tablespace") String tablespace);
    List<TableInfo> getOrphanTables(@Param("tablespace") String tablespace);

    // ======================== 计数统计（原始类型） ========================
    int getChangeCount(int days);
    int getConfirmedChangeCount(int days);
    int getPendingChangeCount(int days);
    int getOpenIssueCount();
    int getIssuesFoundInDays(@Param("days") int days);
    int getFixedIssueCount(@Param("days") int days);
    int getMissingFKCount(@Param("tablespace") String tablespace);
    int getOrphanTableCount(@Param("tablespace") String tablespace);
    int getTablespaceCount(@Param("tablespace") String tablespace);
    int getTableCount(@Param("tablespace") String tablespace);
    int getRelationCount();
    int getAutoDiscoveredCount();
    int getManualConfiguredCount();
    int getPendingReviewCount();
    int getCrossTablespaceRelationCount();
    int getSameTablespaceRelationCount();
    int getApprovedRelationCount();
    String getLastScanTime();
    String getDbStatus();
    String getDbVersion();

    int countApprovedRelation(@Param("tableName") String tableName, @Param("columnName") String columnName);
    int countAnyApprovedRelation(String tableName);

    // ======================== [GovernanceScore] 评分专用统计 ========================

    /**
     * [GovernanceScore] 统计指定表列表近N天的变更总数。
     * TABLE: TABLE_CHANGE_LOG
     * @param tables 表名列表
     * @param days   统计天数
     * @return 变更总数
     */
    int countChangesByTables(@Param("tables") List<String> tables, @Param("days") int days);

    /**
     * [GovernanceScore] 统计指定表列表近N天的未确认变更数 (IS_CONFIRMED=0 or 2)。
     * TABLE: TABLE_CHANGE_LOG
     * @param tables 表名列表
     * @param days   统计天数
     * @return 未确认变更数
     */
    int countUnconfirmedChangesByTables(@Param("tables") List<String> tables, @Param("days") int days);

    /**
     * [GovernanceScore] 统计指定表列表中近N天有变更记录的表数量（去重）。
     * @param tables 表名列表
     * @param days   统计天数
     * @return 有变更的表数量
     */
    int countTablesWithRecentChanges(@Param("tables") List<String> tables, @Param("days") int days);

    /**
     * [GovernanceScore] 统计指定表列表中近N天无任何变更的稳定表数量。
     * Service层公式：tables.size() - countTablesWithRecentChanges
     * @param tables 表名列表（仅用于 SQL 存在性检查）
     * @param days   统计天数
     * @return 稳定表数量
     */
    int countStableTables(@Param("tables") List<String> tables, @Param("days") int days);
}
