package avicit.form.datagovernance.scheduler;

import avicit.form.datagovernance.service.SchedulerControlService;

import avicit.form.datagovernance.dto.ScoreSummaryVO;
import avicit.form.datagovernance.service.GovernanceScoreService;
import avicit.form.datagovernance.service.TableGrowthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * [Phase3] 治理评分自动调度器
 *
 * <p>默认每天凌晨2点自动执行全局评分计算和按部门评分计算，
 * 生成最新快照供排名、趋势、维度分析使用。</p>
 *
 * <p>调度时间通过 {@code datagov.score.cron} 配置控制。</p>
 *
 * @author OracleTrac Team
 * @since V3.6.0
 */
@Component
public class GovernanceScoreScheduler {

    private static final Logger log = LoggerFactory.getLogger(GovernanceScoreScheduler.class);

    @Autowired
    private GovernanceScoreService scoreService;

    @Autowired
    private TableGrowthService tableGrowthService;

    /** 定时任务开关（系统设置页启停真正生效） */
    @Autowired
    private avicit.form.datagovernance.service.SchedulerControlService schedulerControlService;

    /** 评分调度 cron，来源 application.properties */
    @Value("${datagov.score.cron:0 0 2 * * ?}")
    private String scoreCron;

    /**
     * 全局评分每日自动计算
     * <p>生成 GLOBAL 维度的评分快照用于全局排名。</p>
     */
    @Scheduled(cron = "${datagov.score.cron:0 0 2 * * ?}")
    public void dailyGlobalScore() {
        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_SCORE_GLOBAL)) {
            log.info("[ScoreScheduler] 全局评分任务已在系统设置中禁用，跳过本次执行");
            return;
        }
        log.info("[ScoreScheduler] 定时评分计算启动: cron={}, orgType=GLOBAL", scoreCron);
        try {
            ScoreSummaryVO result = scoreService.calculate(null, "SCHEDULED");
            log.info("[ScoreScheduler] 全局评分计算完成: totalScore={}, grade={}, snapId={}",
                     result.getTotalScore(), result.getScoreGrade(), result.getSnapshotId());
        } catch (Exception e) {
            log.error("[ScoreScheduler] 全局评分计算失败", e);
        }
    }

    /**
     * 按部门评分每日自动计算
     * <p>生成 DEPT 维度的评分快照用于部门排名对比。</p>
     */
    @Scheduled(cron = "${datagov.score.cron:0 0 2 * * ?}")
    public void dailyDeptScore() {
        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_SCORE_DEPT)) {
            log.info("[ScoreScheduler] 部门评分任务已在系统设置中禁用，跳过本次执行");
            return;
        }
        log.info("[ScoreScheduler] 定时部门评分计算启动: cron={}, orgType=DEPT", scoreCron);
        try {
            ScoreSummaryVO result = scoreService.calculate("DEPT", "SCHEDULED");
            log.info("[ScoreScheduler] 部门评分计算完成: totalScore={}, grade={}, snapId={}",
                     result.getTotalScore(), result.getScoreGrade(), result.getSnapshotId());
        } catch (Exception e) {
            log.error("[ScoreScheduler] 部门评分计算失败", e);
        }
    }

    /**
     * [P2-1] 数据量快照每日自动采集
     * <p>每天凌晨4点自动采集全量表数据量快照，写入 DG_TABLE_GROWTH_SNAPSHOT，
     * 供数据量趋势分析与高增长预警使用，无需前端手动触发。</p>
     */
    @Scheduled(cron = "0 0 4 * * ?")
    public void dailyGrowthSnapshot() {
        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_GROWTH_SNAPSHOT)) {
            log.info("[ScoreScheduler] 数据量快照任务已在系统设置中禁用，跳过本次执行");
            return;
        }
        log.info("[ScoreScheduler] 开始自动采集数据量快照...");
        try {
            tableGrowthService.collectSnapshot("SCHEDULED");
            log.info("[ScoreScheduler] 数据量快照采集完成");
        } catch (Exception e) {
            log.error("[ScoreScheduler] 数据量快照采集失败: {}", e.getMessage(), e);
        }
    }
}
