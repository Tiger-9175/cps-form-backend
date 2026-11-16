package avicit.form.resultshare.config;

import avicit.form.resultshare.dao.ResultSyncConfigDao;
import avicit.form.resultshare.service.IResultSyncExecuteService;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 数据同步调度器：定时执行增量同步 + 全量对账。
 *
 * <p>扫描频率固定（默认 60 秒），是否真正执行由每个成果类型自己的间隔决定：</p>
 * <ul>
 *   <li>{@code SYNC_INTERVAL_MIN}：自动同步间隔（分钟），0 = 仅手动；</li>
 *   <li>{@code FULL_CHECK_INTERVAL_MIN}：全量对账间隔（分钟），0 = 不对账。</li>
 * </ul>
 *
 * <p><b>为什么用 fixedDelay 而不是 fixedRate</b>：上一轮没跑完时不能叠加下一轮，
 * 否则同一批数据会被并发处理。fixedDelay 天然串行。</p>
 *
 * <p><b>多实例说明</b>：本调度器没有分布式锁，多实例部署会重复执行。
 * 当前为单实例部署；若将来多实例，需加 Redis 锁或改用数据库行锁抢占。</p>
 *
 * @author resultshare Team
 * @since 2026-11-04
 */
@Component
@DS("lcqd")
public class ResultSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(ResultSyncScheduler.class);

    @Autowired
    private ResultSyncConfigDao configDao;

    @Autowired
    private IResultSyncExecuteService executeService;

    /** 调度总开关（关掉后所有成果类型都不会自动跑，手动执行不受影响） */
    @Value("${result-share.sync.enabled:true}")
    private boolean enabled;

    /**
     * 扫描一轮：先跑到期的增量同步，再跑到期的全量对账。
     *
     * <p>单个成果类型失败不影响其余类型。</p>
     */
    @Scheduled(fixedDelayString = "${result-share.sync.scan-ms:60000}",
            initialDelayString = "${result-share.sync.initial-delay-ms:60000}")
    public void scan() {
        if (!enabled) {
            return;
        }
        runSync();
        runReconcile();
    }

    private void runSync() {
        List<Long> categoryIds;
        try {
            categoryIds = configDao.selectDueSyncCategoryIds();
        } catch (Exception e) {
            log.warn("扫描待同步任务失败: {}", e.getMessage());
            return;
        }
        if (categoryIds == null || categoryIds.isEmpty()) {
            return;
        }
        for (Long categoryId : categoryIds) {
            try {
                executeService.executeInternal(categoryId);
                log.info("定时同步完成 categoryId={}", categoryId);
            } catch (Exception e) {
                // executeInternal 内部已写 FAILED 日志，这里只记录调度层异常
                log.warn("定时同步失败 categoryId={}: {}", categoryId, e.getMessage());
            }
        }
    }

    private void runReconcile() {
        List<Long> categoryIds;
        try {
            categoryIds = configDao.selectDueReconcileCategoryIds();
        } catch (Exception e) {
            log.warn("扫描待对账任务失败: {}", e.getMessage());
            return;
        }
        if (categoryIds == null || categoryIds.isEmpty()) {
            return;
        }
        for (Long categoryId : categoryIds) {
            try {
                int deleted = executeService.reconcile(categoryId);
                log.info("全量对账完成 categoryId={} 软删={}", categoryId, deleted);
            } catch (Exception e) {
                log.warn("全量对账失败 categoryId={}: {}", categoryId, e.getMessage());
            }
        }
    }
}
