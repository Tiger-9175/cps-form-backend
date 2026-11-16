package avicit.form.resultshare.dao;

import avicit.form.resultshare.entity.ResultSyncLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * ResultSyncLog 自定义查询入口（XML namespace 指向本接口）。
 * <p>业务层请注入本 Dao，而不是 ResultSyncLogMapper —— 语句绑定在 Dao 的命名空间上。</p>
 */
public interface ResultSyncLogDao extends ResultSyncLogMapper {

    /**
     * 取某成果类型最近的若干条执行日志（按执行时间倒序）。
     *
     * @param categoryId 成果类型主键
     * @param limit      返回条数上限
     * @return 日志列表（可能为空）
     */
    List<ResultSyncLog> selectRecentByCategory(@Param("categoryId") Long categoryId,
                                               @Param("limit") int limit);

    /**
     * 统计最近 N 天失败的同步次数（驾驶舱「采集异常」指标）。
     *
     * @param days 统计窗口天数
     * @return 失败条数
     */
    int countFailedSince(@Param("days") int days);

    /**
     * 最近一次成功同步的时间。
     *
     * @return yyyy-MM-dd HH:mm:ss；从未成功返回 null
     */
    String selectLastSuccessTime();

    /**
     * 最近一次同步（无论成败）的时间。
     *
     * @return yyyy-MM-dd HH:mm:ss；从未执行返回 null
     */
    String selectLastRunTime();
}
