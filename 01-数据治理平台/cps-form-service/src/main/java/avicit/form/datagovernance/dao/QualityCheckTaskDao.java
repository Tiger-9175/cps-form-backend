package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.QualityCheckTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 质量检查任务数据访问接口
 * 记录每次手动/自动质量检查任务的元信息与执行状态
 */
@Mapper
public interface QualityCheckTaskDao {

    void insert(QualityCheckTask task);

    void updateStatus(@Param("id") Long id, @Param("status") String status);

    void updateProgress(@Param("id") Long id,
                        @Param("completedRules") int completedRules,
                        @Param("checkedTables") int checkedTables,
                        @Param("issuesFound") int issuesFound);

    void updateTotalMeta(@Param("id") Long id,
                         @Param("totalRules") long totalRules,
                         @Param("totalTables") long totalTables);

    void finish(@Param("id") Long id,
                @Param("status") String status,
                @Param("errorMsg") String errorMsg);

    QualityCheckTask findById(@Param("id") Long id);

    /**
     * 分页查询检查任务。
     *
     * @param checkMode 检查模式过滤（可空）
     * @param status    任务状态过滤（可空）：RUNNING / COMPLETED / FAILED / CANCELLED
     *                  —— 2026-09-12 新增：原先状态筛选只能在前端对「当前页」做内存过滤，
     *                  导致"执行中的任务在其它页时筛不出来"
     * @param offset    偏移
     * @param limit     每页条数
     */
    List<QualityCheckTask> findByPage(@Param("checkMode") String checkMode,
                                       @Param("status") String status,
                                       @Param("offset") int offset,
                                       @Param("limit") int limit);

    /**
     * 统计检查任务数（过滤条件须与 {@link #findByPage} 完全一致，否则总数与列表对不上）
     */
    int count(@Param("checkMode") String checkMode, @Param("status") String status);

    QualityCheckTask findLatestCompleted();

    /**
     * 回收僵尸任务（P1-6）：把超过超时阈值仍处于 RUNNING 的任务置为 FAILED。
     *
     * <p>进程异常退出会让任务永久停留在 RUNNING，既误导用户，
     * 也让"任务列表"失去可信度。此处按任务自身的 TIMEOUT_MINUTES 判定，
     * 缺省值为 {@code defaultTimeout} 分钟。</p>
     *
     * @param defaultTimeout 缺省超时阈值（分钟）
     * @return 本次回收的任务数
     */
    int reclaimZombieTasks(@Param("defaultTimeout") int defaultTimeout);
}
