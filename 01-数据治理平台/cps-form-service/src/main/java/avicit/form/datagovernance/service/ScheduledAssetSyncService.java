package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 资产对象定时同步（P0.6，2026-11-13）。
 *
 * <p>背景：P0 打通了「表元数据 → 业务对象」的同步接口，但它是手动触发的。
 * 新采集的表（{@code SchemaMonitorService} 每日 03:00 扫描）不会自动建档，
 * 资产目录会逐渐落后于元数据表。本任务每日兜底对齐一次。</p>
 *
 * <p><b>为什么用定时而非「导入即同步」</b>：批量导入是低频动作，但一次可能写入数百条，
 * 在导入事务里同步会显著拖慢导入；而资产目录对实时性要求不高（T+1 足够）。
 * 每日一次全量对齐，代价约 7 秒，不影响任何在线请求。</p>
 *
 * <p><b>幂等</b>：同步方法内部按 {@code BUSINESS_CODE = TABLE_NAME} 判断，
 * 已存在只更新变化字段，重复执行不会产生重复资产。</p>
 *
 * @author datagovernance Team
 * @since 2026-11-13
 */
@Service
@DS("lcqd")
public class ScheduledAssetSyncService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledAssetSyncService.class);

    @Autowired
    private IBusinessObjectService businessObjectService;

    @Autowired
    private SchedulerControlService schedulerControlService;

    /** 是否启用（关闭后可临时停用，不影响手动接口） */
    @Value("${datagov.asset.sync-enabled:true}")
    private boolean syncEnabled;

    /**
     * 每日资产同步。
     *
     * <p>cron 默认 {@code 0 30 4 * * ?}（每天 04:30），与其它任务错开：
     * 02:00/02:10 治理评分 → 02:30 质量检查 → 03:00 结构检查 → 04:00 数据量快照 → 04:30 资产同步。</p>
     */
    @Scheduled(cron = "${datagov.asset.sync-cron:0 30 4 * * ?}")
    public void runDailySync() {
        execute("CRON");
    }

    /**
     * 执行一次同步（cron 与「立即执行」共用入口）。
     *
     * @param trigger 触发来源，仅用于日志（CRON / MANUAL_TRIGGER）
     * @return 同步结果 { skipped, created, updated, metaTotal, failed }
     */
    public Map<String, Object> execute(String trigger) {
        if (!syncEnabled) {
            log.info("资产同步已关闭（datagov.asset.sync-enabled=false），跳过触发={}", trigger);
            Map<String, Object> r = new java.util.LinkedHashMap<>();
            r.put("skipped", true);
            r.put("message", "资产同步已在配置中关闭");
            return r;
        }
        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_ASSET_SYNC)) {
            log.info("资产同步任务已在系统设置中禁用，跳过触发={}", trigger);
            Map<String, Object> r = new java.util.LinkedHashMap<>();
            r.put("skipped", true);
            r.put("message", "资产同步任务已在系统设置中禁用");
            return r;
        }

        long start = System.currentTimeMillis();
        Map<String, Object> result = businessObjectService.syncAssetsFromTableMeta(false);
        long cost = System.currentTimeMillis() - start;

        if (result != null && result.get("error") == null) {
            schedulerControlService.markJobRun(SchedulerControlService.JOB_ASSET_SYNC);
        }
        log.info("[资产同步] 触发={}, 耗时={}ms, 结果={}", trigger, cost, result);
        return result;
    }
}
