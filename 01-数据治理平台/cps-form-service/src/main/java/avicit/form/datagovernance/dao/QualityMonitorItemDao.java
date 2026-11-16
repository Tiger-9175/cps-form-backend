package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.QualityMonitorItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 监控条目数据访问接口
 *
 * <p>监控条目是检查任务的范围来源。本 DAO 提供两类能力：</p>
 * <ul>
 *   <li><b>依据清单查询</b>：标准驱动字段（{@link #findStandardFields}）、
 *       孤立表（{@link #findOrphanTables}）—— 供"一键生成条目"使用</li>
 *   <li><b>条目维护</b>：分页查询、批量插入、状态更新、删除</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@Mapper
public interface QualityMonitorItemDao {

    // ==================== 依据清单（生成条目的来源） ====================

    /**
     * 标准驱动清单：绑定了标准条目的字段。
     *
     * <p>数据来源 {@code DATA_STANDARD_BINDING} 关联 {@code DATA_STANDARD_ITEM}
     * 取标准名与标准类型。仅返回受控库范围内的表。</p>
     *
     * @return 字段清单：tableOwner / tableName / columnName / tablespaceName /
     *         standardItemId / standardName / standardType / standardValue / bindReason
     */
    List<Map<String, Object>> findStandardFields();

    /**
     * 孤立表清单：无关系配置 ∪ 无真实外键。
     *
     * <p>孤立类型判定：</p>
     * <ul>
     *   <li>{@code NO_CONFIG} —— 有关系配置？否；有真实外键？是</li>
     *   <li>{@code NO_FK} —— 有关系配置？是；有真实外键？否</li>
     *   <li>{@code BOTH} —— 两者皆无（真正的孤岛表）</li>
     * </ul>
     *
     * @return 孤表清单：tableOwner / tableName / tablespaceName / hasConfig /
     *         hasFk / orphanType / tableComments
     */
    List<Map<String, Object>> findOrphanTables();

    // ==================== 范围预览（P1-5） ====================

    /**
     * 查询启用条目覆盖的表清单（去重后按「表空间+表名」聚合）。
     *
     * <p>该集合与检查引擎 {@code scopeType='MONITOR_CONFIG'} 的取数口径完全一致，
     * 用于前端"本次将扫描 N 张表"的预览，避免用户对范围无感知。</p>
     *
     * @param limit 返回条数上限（预览用途，避免全量返回）
     * @return 表清单：tablespaceName / tableName / tableOwner
     */
    List<Map<String, Object>> findScopeTables(@Param("limit") int limit);

    /**
     * 统计启用条目覆盖的表数（去重后按「表空间+表名」）。
     *
     * @return 覆盖表数
     */
    int countScopeTables();

    // ==================== 条目维护 ====================

    /**
     * 分页查询监控条目。
     *
     * @param item 查询条件（sourceType / status / keyword / pageNum / pageSize）
     * @return 条目列表
     */
    List<QualityMonitorItem> selectPage(QualityMonitorItem item);

    /**
     * 统计监控条目总数（与 {@link #selectPage} 条件一致）。
     *
     * @param item 查询条件
     * @return 总条数
     */
    int selectCount(QualityMonitorItem item);

    /**
     * 按来源类型统计条目数与启用数。
     *
     * @return 分组统计：sourceType / total / enabled / columnLevel
     */
    List<Map<String, Object>> countBySourceType();

    /**
     * 按主键查询条目。
     *
     * @param id 主键
     * @return 条目，不存在时返回 null
     */
    QualityMonitorItem selectById(@Param("id") Long id);

    /**
     * 批量插入监控条目（幂等：ITEM_CODE 已存在的条目自动跳过）。
     *
     * <p>ID 由序列逐行取号，{@code WHERE NOT EXISTS} 保证重复生成不产生重复条目，
     * 也不会覆盖人工修改过的条目。返回值为<b>实际新增</b>的行数。</p>
     *
     * @param list 条目列表
     * @return 实际新增行数
     */
    int batchInsert(@Param("list") List<QualityMonitorItem> list);

    /**
     * 更新条目状态（启用/停用）。
     *
     * @param id       主键
     * @param status   目标状态 ENABLED / DISABLED
     * @param updateBy 操作人
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("updateBy") String updateBy);

    /**
     * 按主键删除条目。
     *
     * @param id 主键
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);

    /**
     * 删除某来源类型的全部自动生成条目（用于重新生成前清理）。
     *
     * @param sourceType 来源类型
     * @return 影响行数
     */
    int deleteAutoBySourceType(@Param("sourceType") String sourceType);
}
