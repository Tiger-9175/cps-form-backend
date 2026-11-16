package avicit.form.resultshare.service;

import avicit.form.resultshare.entity.ResultSyncLog;

/**
 * 数据同步执行服务（「执行同步」按钮）。
 *
 * <p>一次调用 = 一个批次（上限取配置的 {@code MAX_ROWS}，默认 500 行），
 * 在同一本地事务内完成「主表增改 + EAV 值重建 + 检索列重算 + 水位推进」，
 * 任一步失败整批回滚，并<b>在事务外</b>写入失败日志留痕。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public interface IResultSyncExecuteService {

    /**
     * 执行一次增量同步。
     *
     * @param categoryId 成果类型主键
     * @return 本次执行结果（已落 RS_SYNC_LOG）
     */
    ResultSyncLog execute(Long categoryId);

    /**
     * 执行一次增量同步（内部入口，<b>不做管理员校验</b>）。
     *
     * <p>定时任务线程没有 RequestContext，无法通过 {@link #execute(Long)} 的权限闸门，
     * 故单独暴露此入口；供调度器调用，不要直接暴露给 HTTP 层。</p>
     *
     * @param categoryId 成果类型主键
     * @return 本次执行结果
     */
    ResultSyncLog executeInternal(Long categoryId);

    /**
     * 全量对账：把源端已不存在的同步记录置入回收站（软删，可恢复）。
     *
     * <p><b>危险操作</b>：要求源 SQL 返回的是全量数据。若源 SQL 自带过滤条件，
     * 被过滤掉的记录会被误判为"源端已删除"。因此该能力默认关闭
     * （{@code FULL_CHECK_INTERVAL_MIN = 0}）。</p>
     *
     * @param categoryId 成果类型主键
     * @return 本次软删的记录数
     */
    int reconcile(Long categoryId);
}
