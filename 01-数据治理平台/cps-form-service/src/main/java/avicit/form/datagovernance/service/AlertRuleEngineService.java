package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Date;

/**
 * 预警规则引擎服务
 * 周期性评估所有启用的预警规则，触发后写入 DG_QUALITY_ALERT 表；
 * 也可由 QualityCheckService.runQualityCheck() 完成后手动调用。
 *
 * <p>conditionJson 中支持的 metric：</p>
 * <ul>
 *   <li>nullRate - DG_QUALITY_ISSUE 中 ISSUE_TYPE IN ('NULL_RATE','NULL_VALUE') 的数量</li>
 *   <li>qualityIssueCount - DG_QUALITY_ISSUE 中 STATUS='OPEN' 的数量</li>
 *   <li>securityRiskCount - DATA_SECURITY_RISK 中 STATUS != 'RESOLVED' 的数量</li>
 *   <li>governanceScore - DG_GOVERNANCE_SCORE_SNAPSHOT 最新评分</li>
 *   <li>tableSize - DG_TABLE_GROWTH_SNAPSHOT 最新数据量</li>
 *   <li>missingFkCount / duplicatePkCount - DG_QUALITY_ISSUE 对应类型计数</li>
 *   <li>其他 metric 暂返回 0，不触发预警</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
@Service
@DS("lcqd")
public class AlertRuleEngineService {

    private static final Logger log = LoggerFactory.getLogger(AlertRuleEngineService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private GovernanceCalendarService governanceCalendarService;

    /** 定时任务开关（系统设置页启停真正生效） */
    @Autowired
    private SchedulerControlService schedulerControlService;

    /**
     * 每 30 分钟自动评估所有启用的预警规则
     */
    @Scheduled(cron = "0 */30 * * * ?")
    public void evaluateRulesScheduled() {
        evaluateRules();
    }

    /**
     * 评估所有启用的预警规则，触发后写入 DG_QUALITY_ALERT。
     * 可由调度器或 QualityCheckService.runQualityCheck() 调用。
     *
     * @return {triggered: 触发条数, failed: 评估失败的规则数, failedRules: 失败明细}
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> evaluateRules() {
        if (!schedulerControlService.isJobEnabled(SchedulerControlService.JOB_ALERT_EVAL)) {
            log.info("预警规则评估已在系统设置中禁用，跳过本次执行");
            Map<String, Object> skipped = new java.util.LinkedHashMap<>();
            skipped.put("triggered", 0);
            skipped.put("failed", 0);
            skipped.put("message", "预警规则评估已在系统设置中禁用");
            return skipped;
        }
        log.info("开始评估预警规则...");
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        String sql = "SELECT ID, RULE_NAME, RULE_TYPE, SEVERITY, "
                + "DBMS_LOB.SUBSTR(CONDITION_JSON, 4000, 1) AS CONDITION_JSON, DESCRIPTION "
                + "FROM DG_ALERT_RULE WHERE ENABLED = 1";
        List<Map<String, Object>> rules;
        try {
            rules = jdbcTemplate.queryForList(sql);
        } catch (Exception e) {
            log.error("ALERT_RULE 表查询失败，本次预警评估未执行: {}", e.getMessage(), e);
            result.put("triggered", 0);
            result.put("failed", 0);
            result.put("message", "预警规则表查询失败，本次评估未执行：" + e.getMessage());
            return result;
        }

        int triggered = 0;
        // 评估失败的规则：不能当成“没触发”，必须显式暴露（原实现只打 warn 后继续）
        List<String> failedRules = new java.util.ArrayList<>();
        for (Map<String, Object> rule : rules) {
            try {
                Long ruleId = toLong(rule.get("ID"));
                String ruleName = str(rule.get("RULE_NAME"));
                String ruleType = str(rule.get("RULE_TYPE"));
                String severity = str(rule.get("SEVERITY"));
                String conditionJson = str(rule.get("CONDITION_JSON"));
                String description = str(rule.get("DESCRIPTION"));

                JsonNode cond;
                try {
                    cond = objectMapper.readTree(conditionJson);
                } catch (Exception pe) {
                    failedRules.add(ruleName + "：conditionJson 解析失败（" + pe.getMessage() + "）");
                    log.error("规则 {} conditionJson 解析失败，计入失败规则: {}", ruleId, pe.getMessage());
                    continue;
                }
                String metric = cond.path("metric").asText("");
                String operator = cond.path("operator").asText(">");
                double threshold = cond.path("threshold").asDouble(0);
                String tableName = cond.has("tableName") ? cond.path("tableName").asText() : null;

                double currentValue = queryMetricValue(metric, tableName);
                boolean matched = compare(currentValue, operator, threshold);
                if (!matched) {
                    continue;
                }

                // 触发预警，写入 DG_QUALITY_ALERT
                insertAlert(ruleId, ruleName, ruleType, severity, metric, tableName,
                        currentValue, threshold, description);
                triggered++;
                log.info("规则 {} [{}] 触发预警，metric={}, 当前值={}, 阈值={}",
                        ruleId, ruleName, metric, currentValue, threshold);
            } catch (Exception e) {
                // 指标查询失败/规则配置错误不能当成“当前值=0 → 未触发”，否则缺陷被完全隐藏
                failedRules.add(str(rule.get("RULE_NAME")) + "：" + e.getMessage());
                log.error("预警规则评估失败: rule={}, name={}, error={}",
                        rule.get("ID"), rule.get("RULE_NAME"), e.getMessage(), e);
            }
        }
        if (failedRules.isEmpty()) {
            log.info("预警规则评估完成，共触发 {} 条预警", triggered);
        } else {
            log.error("预警规则评估完成：触发 {} 条，评估失败 {} 条（本次结果不完整）",
                    triggered, failedRules.size());
        }

        // 自动同步治理日历事件（若有预警触发）
        if (triggered > 0) {
            try {
                String desc = "本次评估触发 " + triggered + " 条预警，请及时关注质量预警页面处理";
                governanceCalendarService.syncEvent(
                        GovernanceCalendarService.ET_SECURITY_ALERT,
                        "质量预警 - " + triggered + " 条规则触发",
                        desc,
                        new Date(),
                        null,
                        "SYSTEM",
                        GovernanceCalendarService.ST_PENDING,
                        null,
                        GovernanceCalendarService.SM_QUALITY,
                        System.currentTimeMillis());
            } catch (Exception ex) {
                log.warn("预警规则评估后同步治理日历失败: {}", ex.getMessage());
            }
        }

        result.put("triggered", triggered);
        result.put("failed", failedRules.size());
        if (!failedRules.isEmpty()) {
            result.put("failedRules", failedRules);
        }
        return result;
    }

    // ==================== 内部方法 ====================

    /**
     * 查询指定 metric 的当前指标值
     */
    private double queryMetricValue(String metric, String tableName) {
        // 2026-11-07：配置缺失/指标未实现都不能返回 0（=“当前值 0 → 未触发”），
        // 否则规则永久失效且无人察觉。抛出后由 evaluateRules 计入失败规则并对外返回原因。
        if (metric == null || metric.trim().isEmpty()) {
            throw new DataGovernanceException("预警规则未配置 metric，无法评估");
        }
        switch (metric) {
            case "nullRate":
                return queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE ISSUE_TYPE IN ('NULL_RATE','NULL_VALUE') AND STATUS = 'OPEN'");
            case "qualityIssueCount":
                return queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE STATUS = 'OPEN'");
            case "securityRiskCount":
                return queryForInt(
                        "SELECT COUNT(*) FROM DATA_SECURITY_RISK WHERE STATUS != 'RESOLVED'");
            case "governanceScore":
                Double score = queryForDouble(
                        "SELECT TOTAL_SCORE FROM DG_GOVERNANCE_SCORE_SNAPSHOT "
                                + "ORDER BY SNAPSHOT_DATE DESC, ID DESC FETCH FIRST 1 ROWS ONLY");
                return score != null ? score : 0;
            case "tableSize":
                Long size = queryForLong(
                        "SELECT MAX(NUM_ROWS) FROM DG_TABLE_GROWTH_SNAPSHOT "
                                + "WHERE SNAPSHOT_TIME = (SELECT MAX(SNAPSHOT_TIME) FROM DG_TABLE_GROWTH_SNAPSHOT)");
                return size != null ? size : 0;
            case "missingFkCount":
                return queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE ISSUE_TYPE = 'MISSING_FOREIGN_KEY' AND STATUS = 'OPEN'");
            case "duplicatePkCount":
                return queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE ISSUE_TYPE = 'DUPLICATE_KEY' AND STATUS = 'OPEN'");
            case "lastUpdateDays":
            case "apiErrorRate":
            case "collectFailRate":
            case "standardCoverage":
            case "metaMissingRate":
            case "permExpireDays":
            case "unmaskedSensitiveCount":
            default:
                throw new DataGovernanceException("指标 [" + metric + "] 尚未实现，无法评估该规则");
        }
    }

    /**
     * 写入一条预警记录
     */
    private void insertAlert(Long ruleId, String ruleName, String ruleType, String severity,
                             String metric, String tableName,
                             double currentValue, double threshold, String description) {
        String alertType = mapAlertType(ruleType, metric);
        String title = ruleName + " - 已触发";
        String desc = "规则 [" + ruleName + "] 触发：" + metric + " 当前值=" + currentValue
                + " " + (description == null ? "" : description);
        String detectedValue = String.valueOf(currentValue);
        String thresholdStr = String.valueOf(threshold);

        String sql = "INSERT INTO DG_QUALITY_ALERT (ID, RULE_ID, ALERT_TYPE, SEVERITY, TABLE_NAME, "
                + "COLUMN_NAME, TITLE, DESCRIPTION, DETECTED_VALUE, THRESHOLD, ACKNOWLEDGED, "
                + "ACKNOWLEDGED_BY, ACKNOWLEDGED_AT, CREATED_AT, UPDATED_AT) "
                + "VALUES (SEQ_DG_QUALITY_ALERT.NEXTVAL, ?, ?, ?, ?, NULL, ?, ?, ?, ?, 0, NULL, NULL, SYSDATE, SYSDATE)";
        // 2026-11-06：写入失败不再吞掉——原实现只 warn，随后仍 triggered++，
        // 造成“统计说触发了 N 条、预警表里却查不到”。抛出后由 evaluateRules 计入失败规则。
        jdbcTemplate.update(sql, ruleId, alertType, severity, tableName,
                title, desc, detectedValue, thresholdStr);
    }

    /**
     * 根据规则类型/指标映射预警类型（DG_QUALITY_ALERT.ALERT_TYPE）
     */
    private String mapAlertType(String ruleType, String metric) {
        if (ruleType == null) return "QUALITY";
        switch (ruleType) {
            case "SECURITY": return "SECURITY";
            case "GOVERNANCE": return "GOVERNANCE";
            case "PERFORMANCE": return "PERFORMANCE";
            case "QUALITY":
            default:
                if ("duplicatePkCount".equals(metric)) return "DUPLICATE";
                if ("nullRate".equals(metric)) return "NULL_RATIO";
                if ("missingFkCount".equals(metric)) return "CONSISTENCY";
                return "QUALITY";
        }
    }

    /**
     * 比较当前值与阈值是否满足触发条件
     */
    private boolean compare(double current, String operator, double threshold) {
        if (operator == null) operator = ">";
        switch (operator) {
            case ">": return current > threshold;
            case "<": return current < threshold;
            case ">=": return current >= threshold;
            case "<=": return current <= threshold;
            case "==": return current == threshold;
            case "!=": return current != threshold;
            default: return current > threshold;
        }
    }

    // ==================== 辅助方法 ====================

    // 说明（2026-11-06）：指标查询失败时原实现返回 0，等于宣称“当前值=0 → 规则未触发”，
    // 指标表缺失/字段变更会被完全隐藏。现改为抛出，由 evaluateRules 计入失败规则并对外返回。
    private Integer queryForInt(String sql, Object... args) {
        try {
            Integer v = jdbcTemplate.queryForObject(sql, Integer.class, args);
            return v != null ? v : 0;
        } catch (Exception e) {
            throw new DataGovernanceException("预警指标查询失败：" + e.getMessage(), e);
        }
    }

    private Long queryForLong(String sql, Object... args) {
        try {
            Long v = jdbcTemplate.queryForObject(sql, Long.class, args);
            return v != null ? v : 0L;
        } catch (Exception e) {
            throw new DataGovernanceException("预警指标查询失败：" + e.getMessage(), e);
        }
    }

    private Double queryForDouble(String sql, Object... args) {
        try {
            Double v = jdbcTemplate.queryForObject(sql, Double.class, args);
            return v != null ? v : 0.0;
        } catch (Exception e) {
            throw new DataGovernanceException("预警指标查询失败：" + e.getMessage(), e);
        }
    }

    private Long toLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number) return ((Number) o).longValue();
        try { return Long.parseLong(String.valueOf(o)); } catch (Exception e) { return null; }
    }

    private String str(Object o) {
        if (o == null) return "";
        String s = String.valueOf(o).trim();
        return "null".equals(s) ? "" : s;
    }
}
