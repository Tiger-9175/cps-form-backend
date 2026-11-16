package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 定时任务开关与执行记录（P1-1 配套）。
 *
 * <p>背景：平台调度基于 Spring {@code @Scheduled}，而 {@code SYSTEM_SCHEDULE} 表此前只是
 * 「展示壳」——改 ENABLED 不影响任务是否真的执行，点「立即执行」只更新时间戳。
 * 本服务把表里的开关与执行记录接入真实定时任务：</p>
 *
 * <ul>
 *   <li>{@link #isJobEnabled(String)}：任务入口先判断开关，disabled 直接跳过；</li>
 *   <li>{@link #markJobRun(String)}：任务执行后回写 {@code LAST_RUN_TIME}。</li>
 * </ul>
 *
 * <p><b>默认值约定</b>：表不存在 / 无该 JOB_NAME 记录 / 查询异常时一律视为「启用」，
 * 保证接入本服务不会意外中断既有调度。</p>
 *
 * @author datagovernance Team
 * @since 2026-11-07
 */
@Service
@DS("lcqd")
public class SchedulerControlService {

    private static final Logger log = LoggerFactory.getLogger(SchedulerControlService.class);

    // ===== JOB_NAME 常量：与 SYSTEM_SCHEDULE.JOB_NAME 保持一致 =====
    /** 元数据/结构变更检查（SchemaMonitorService.dailyCheck） */
    public static final String JOB_SCHEMA_MONITOR = "SCHEMA_MONITOR_DAILY";
    /** 质量抽样扫描（ScheduledSamplingService.scanAndExecute） */
    public static final String JOB_SAMPLING = "QUALITY_SAMPLING";
    /** 预警规则评估（AlertRuleEngineService.evaluateRules） */
    public static final String JOB_ALERT_EVAL = "ALERT_RULE_EVAL";
    /** 全局治理评分（GovernanceScoreScheduler.dailyGlobalScore） */
    public static final String JOB_SCORE_GLOBAL = "GOVERNANCE_SCORE_GLOBAL";
    /** 部门治理评分（GovernanceScoreScheduler.dailyDeptScore） */
    public static final String JOB_SCORE_DEPT = "GOVERNANCE_SCORE_DEPT";
    /** 数据量快照（GovernanceScoreScheduler.dailyGrowthSnapshot） */
    public static final String JOB_GROWTH_SNAPSHOT = "TABLE_GROWTH_SNAPSHOT";
    /** 每日质量检查（ScheduledQualityCheckService.runDailyCheck，P0-2 配套） */
    public static final String JOB_QUALITY_CHECK = "QUALITY_CHECK_DAILY";
    /** 每日资产同步（ScheduledAssetSyncService.runDailySync，P0.6 配套） */
    public static final String JOB_ASSET_SYNC = "ASSET_SYNC_DAILY";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 任务是否启用。
     *
     * @param jobName SYSTEM_SCHEDULE.JOB_NAME
     * @return true=启用（默认）；false=表里显式关闭
     */
    public boolean isJobEnabled(String jobName) {
        if (jobName == null || jobName.trim().isEmpty()) {
            return true;
        }
        try {
            Integer enabled = jdbcTemplate.queryForObject(
                    "SELECT ENABLED FROM SYSTEM_SCHEDULE WHERE JOB_NAME = ?", Integer.class, jobName);
            return enabled == null || enabled == 1;
        } catch (EmptyResultDataAccessException e) {
            // 表里没有该任务记录：默认启用，避免上线后调度被静默关掉
            return true;
        } catch (Exception e) {
            log.debug("查询调度开关失败，按启用处理: job={}, 原因={}", jobName, e.getMessage());
            return true;
        }
    }

    /**
     * 回写任务最近执行时间（失败不影响任务本身）。
     *
     * @param jobName SYSTEM_SCHEDULE.JOB_NAME
     */
    public void markJobRun(String jobName) {
        if (jobName == null || jobName.trim().isEmpty()) {
            return;
        }
        try {
            jdbcTemplate.update(
                    "UPDATE SYSTEM_SCHEDULE SET LAST_RUN_TIME = SYSDATE WHERE JOB_NAME = ?", jobName);
        } catch (Exception e) {
            log.debug("回写任务执行时间失败（表可能不存在）: job={}, 原因={}", jobName, e.getMessage());
        }
    }
}
