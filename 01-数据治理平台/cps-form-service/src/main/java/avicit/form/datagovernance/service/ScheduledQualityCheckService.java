package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * 质量检查定时任务（P0-2 配套，2026-11-09）。
 *
 * <p>把「检查任务」从纯手工触发改为可定时执行：按 cron 创建一条检查任务并**异步**执行，
 * 与手工任务共用同一套任务表与问题表，只是 {@code CHECK_MODE='AUTO'}、
 * {@code SCOPE_SOURCE='SCHEDULED'}，便于在任务列表里区分来源。</p>
 *
 * <p><b>为什么必须异步</b>：全库检查（607 张表 × 25 条规则）耗时可达数分钟，
 * 首版做成同步，实测「立即执行」HTTP 请求 180 秒超时（任务实际在跑，前端拿不到响应）。
 * 现改为：创建任务后提交线程池，接口立即返回 taskId，前端凭 taskId 轮询。</p>
 *
 * <p><b>开关</b>：接入 {@link SchedulerControlService}，系统设置页关闭
 * {@code QUALITY_CHECK_DAILY} 后 cron 触发会被跳过；「立即执行」走同一入口，同样受开关约束。</p>
 *
 * <p><b>可配置项</b>（application yml）：</p>
 * <ul>
 *   <li>{@code datagov.quality.check-cron}：cron 表达式，默认每天 02:30</li>
 *   <li>{@code datagov.quality.check-scope}：检查范围，默认 ALL；可填 TABLESPACE / TABLE</li>
 *   <li>{@code datagov.quality.check-rules}：规则类型 JSON 数组，留空表示全部类型。
 *       注意：留空会执行结构类规则（孤立表/缺注释/缺主键），在 600+ 表规模下单次可产出数千条问题；
 *       若只想要数据级校验，配置为 {@code ["FORMAT","VALUE_RANGE","NULL_RATE","DUPLICATE_RATE"]}。</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-11-09
 */
@Service
@DS("lcqd")
public class ScheduledQualityCheckService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledQualityCheckService.class);

    @Autowired
    private QualityCheckService qualityCheckService;

    @Autowired
    private QualityCheckTaskService qualityCheckTaskService;

    @Autowired
    private SchedulerControlService schedulerControlService;

    /** 通用异步线程池（AsyncConfig#taskExecutor），与手工检查共用 */
    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    /** 检查范围：ALL / TABLESPACE / TABLE */
    @Value("${datagov.quality.check-scope:ALL}")
    private String checkScope;

    /** 规则类型过滤（JSON 数组字符串），空表示全部规则 */
    @Value("${datagov.quality.check-rules:}")
    private String checkRules;

    /**
     * 每日定时质量检查。
     *
     * <p>cron 默认 {@code 0 30 2 * * ?}（每天 02:30），与结构检查（03:00）、
     * 评分（02:00/02:10）、数据量快照（04:00）错开，避免同一时刻抢占数据库连接。</p>
     */
    @Scheduled(cron = "${datagov.quality.check-cron:0 30 2 * * ?}")
    public void runDailyCheck() {
        Map<String, Object> result = execute("CRON");
        if (Boolean.TRUE.equals(result.get("skipped"))) {
            log.info("定时质量检查已跳过：{}", result.get("message"));
        } else {
            log.info("定时质量检查已提交：taskId={}", result.get("taskId"));
        }
    }

    /**
     * 提交一次检查（cron 与「立即执行」共用入口）。
     *
     * <p>同步部分只做「开关判断 + 建任务」（毫秒级），扫描本身提交线程池执行，
     * 因此接口不会超时。</p>
     *
     * @param trigger 触发来源，仅用于日志与返回文案（CRON / MANUAL_TRIGGER）
     * @return { skipped, submitted, taskId, message }
     */
    public Map<String, Object> execute(String trigger) {
        Map<String, Object> result = new LinkedHashMap<>();

        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_QUALITY_CHECK)) {
            result.put("skipped", true);
            result.put("submitted", false);
            result.put("message", "质量检查任务已在系统设置中禁用");
            return result;
        }

        final String scope = (checkScope == null || checkScope.trim().isEmpty()) ? "ALL" : checkScope.trim();
        final String ruleConfig = (checkRules == null || checkRules.trim().isEmpty()) ? null : checkRules.trim();
        final String operator = "system";
        String taskName = "质量检查-定时-" + new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());

        final Long taskId;
        try {
            // CHECK_MODE=AUTO 与手工任务区分；SCOPE_SOURCE=SCHEDULED 便于按来源筛选
            taskId = qualityCheckTaskService.createTask(
                    taskName, "AUTO", scope, null, ruleConfig, 0, 0, operator, "SCHEDULED");
        } catch (Exception e) {
            log.error("[定时质量检查] 创建任务失败: {}", e.getMessage(), e);
            result.put("skipped", false);
            result.put("submitted", false);
            result.put("message", "创建检查任务失败：" + e.getMessage());
            return result;
        }

        // 异步执行：全库扫描耗时可达数分钟，同步会撑爆 HTTP 超时
        taskExecutor.execute(() -> {
            try {
                Map<String, Object> runResult =
                        qualityCheckService.runQualityCheck(scope, null, ruleConfig, operator, taskId);
                schedulerControlService.markJobRun(SchedulerControlService.JOB_QUALITY_CHECK);
                log.info("[定时质量检查] 完成: taskId={}, 结果={}", taskId, runResult);
            } catch (Exception e) {
                // 任务状态由 runQualityCheck 内部标记失败，此处只记录，不抛出（避免影响下一次调度）
                log.error("[定时质量检查] 执行失败: taskId={}, 原因={}", taskId, e.getMessage(), e);
            }
        });

        result.put("skipped", false);
        result.put("submitted", true);
        result.put("taskId", taskId);
        result.put("message", "检查任务已提交，后台执行中（taskId=" + taskId + "）");
        log.info("[定时质量检查] 已提交: trigger={}, taskId={}, scope={}, rules={}",
                trigger, taskId, scope, ruleConfig == null ? "ALL" : ruleConfig);
        return result;
    }
}
