package avicit.form.resultshare.dao;

import avicit.form.resultshare.entity.ResultSyncConfig;
import org.apache.ibatis.annotations.Param;

/**
 * ResultSyncConfig 自定义查询入口（XML namespace 指向本接口）。
 * <p>业务层请注入本 Dao，而不是 ResultSyncConfigMapper —— 语句绑定在 Dao 的命名空间上。</p>
 */
public interface ResultSyncConfigDao extends ResultSyncConfigMapper {

    /**
     * 按成果类型取同步配置（UNIQUE(CATEGORY_ID) 保证最多一条）。
     *
     * @param categoryId 成果类型主键
     * @return 配置；不存在时返回 null
     */
    ResultSyncConfig selectByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 推进增量水位（仅同步事务内调用，随事务一起回滚/提交）。
     *
     * @param id             配置主键
     * @param lastWatermark  本批增量列最大值；为空表示全量差集模式，不推进
     * @param lastExternalId 复合游标续传位点
     * @return 影响行数
     */
    int updateWatermark(@Param("id") Long id,
                        @Param("lastWatermark") String lastWatermark,
                        @Param("lastExternalId") String lastExternalId);

    /**
     * 更新「最近执行」信息（失败时也在事务外单独调用，保证留痕）。
     *
     * @param id         配置主键
     * @param lastResult 结果摘要（截断至 500）
     * @return 影响行数
     */
    int updateLastRun(@Param("id") Long id, @Param("lastResult") String lastResult);

    /**
     * 到期待自动同步的成果类型（SYNC_INTERVAL_MIN > 0 且距上次执行已超间隔）。
     *
     * @return 成果类型主键
     */
    java.util.List<Long> selectDueSyncCategoryIds();

    /**
     * 到期需全量对账的成果类型（FULL_CHECK_INTERVAL_MIN > 0 且距上次对账已超间隔）。
     *
     * @return 成果类型主键
     */
    java.util.List<Long> selectDueReconcileCategoryIds();

    /**
     * 记录一次全量对账时间。
     *
     * @param id 配置主键
     * @return 影响行数
     */
    int updateLastFullCheck(@Param("id") Long id);
}
