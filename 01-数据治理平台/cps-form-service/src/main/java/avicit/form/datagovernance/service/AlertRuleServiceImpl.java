package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.dao.AlertRuleMapper;
import avicit.form.datagovernance.entity.AlertRule;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 预警规则 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现。
 * 额外保留原 AlertRuleService 的规则测试业务逻辑（指标查询与示例记录）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class AlertRuleServiceImpl
        extends BaseServiceImpl<AlertRuleMapper, AlertRule>
        implements IAlertRuleService {

    private static final Logger log = LoggerFactory.getLogger(AlertRuleServiceImpl.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 旧 Service 使用 JdbcTemplate 查询指标表，此处保留以支持规则测试逻辑
     */
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 新增预警规则：保留原创建默认值业务逻辑
     */
    @Override
    public boolean save(AlertRule entity) {
        if (entity.getName() == null) entity.setName("新规则");
        if (entity.getRuleType() == null) entity.setRuleType("QUALITY");
        if (entity.getSeverity() == null) entity.setSeverity("MEDIUM");
        if (entity.getConditionJson() == null) entity.setConditionJson("{}");
        if (entity.getDescription() == null) entity.setDescription("");
        if (entity.getEnabled() == null) entity.setEnabled(1);
        if (entity.getNotifyChannels() == null) entity.setNotifyChannels("WEB");
        entity.setCreateBy("admin");
        return super.save(entity);
    }

    /**
     * 测试预警规则：解析 conditionJson，根据 metric 查询对应指标当前值，
     * 比较是否触发，并返回示例记录。
     */
    @Override
    public Map<String, Object> test(Long id) {
        log.info("测试预警规则: id={}", id);
        AlertRule rule = baseMapper.selectById(id);
        if (rule == null) {
            return null;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("ruleId", id);
        result.put("ruleName", rule.getName());
        result.put("testTime", LocalDateTime.now().format(FMT));

        String conditionJson = rule.getConditionJson() != null ? rule.getConditionJson() : "{}";
        JsonNode cond;
        try {
            cond = objectMapper.readTree(conditionJson);
        } catch (Exception e) {
            log.warn("规则 {} conditionJson 解析失败: {}", id, e.getMessage());
            result.put("matched", false);
            result.put("matchedCount", 0);
            result.put("message", "条件配置解析失败");
            return result;
        }

        String metric = cond.path("metric").asText("");
        String operator = cond.path("operator").asText(">");
        double threshold = cond.path("threshold").asDouble(0);
        String tableName = cond.has("tableName") ? cond.path("tableName").asText() : null;

        // 查询当前指标值（失败必须显式返回错误，不能显示成“规则未命中”）
        MetricValue mv;
        try {
            mv = queryMetricValue(metric, tableName);
        } catch (Exception e) {
            log.error("测试预警规则时指标查询失败: id={}, metric={}, error={}", id, metric, e.getMessage(), e);
            result.put("matched", false);
            result.put("matchedCount", 0);
            result.put("error", true);
            result.put("message", "指标查询失败：" + e.getMessage());
            return result;
        }
        boolean matched = compare(mv.currentValue, operator, threshold);
        int matchedCount = matched ? Math.max(1, (int) Math.round(mv.currentValue)) : 0;

        result.put("matched", matched);
        result.put("matchedCount", matchedCount);
        result.put("message", matched ? "规则命中" : "规则未命中");

        // 示例记录
        Map<String, Object> sampleRecord = new HashMap<>();
        sampleRecord.put("tableName", tableName != null ? tableName : "—");
        sampleRecord.put("metric", metric);
        sampleRecord.put("currentValue", mv.currentValue);
        sampleRecord.put("threshold", threshold);
        sampleRecord.put("value", formatValue(mv.currentValue, metric));
        sampleRecord.put("operator", operator);
        sampleRecord.put("status", matched ? "EXCEEDED" : "NORMAL");
        result.put("sampleRecord", sampleRecord);

        // 示例记录列表（最多 5 条）
        if (mv.sampleRecords != null && !mv.sampleRecords.isEmpty()) {
            int limit = Math.min(5, mv.sampleRecords.size());
            result.put("sampleRecords", mv.sampleRecords.subList(0, limit));
        } else {
            result.put("sampleRecords", new ArrayList<>());
        }
        return result;
    }

    // ==================== 指标查询 ====================

    /**
     * 查询指定 metric 的当前指标值与示例记录
     */
    private MetricValue queryMetricValue(String metric, String tableName) {
        MetricValue mv = new MetricValue();
        // 2026-11-07：配置缺失/指标未实现不能返回 0（会被显示成“规则未命中”），
        // 统一抛出，由 test() 返回 error=true + 原因。
        if (metric == null || metric.trim().isEmpty()) {
            throw new DataGovernanceException("预警规则未配置 metric，无法评估");
        }
        switch (metric) {
            case "nullRate":
                // 查询 DG_QUALITY_ISSUE 中 ISSUE_TYPE='NULL_RATE' 或 'NULL_VALUE' 的数量
                mv.currentValue = queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE ISSUE_TYPE IN ('NULL_RATE','NULL_VALUE') AND STATUS = 'OPEN'");
                mv.sampleRecords = querySafe(
                        "SELECT TABLE_NAME AS \"tableName\", COLUMN_NAME AS \"columnName\", "
                                + "SEVERITY AS \"severity\", DESCRIPTION AS \"description\" "
                                + "FROM DG_QUALITY_ISSUE WHERE ISSUE_TYPE IN ('NULL_RATE','NULL_VALUE') "
                                + "AND STATUS = 'OPEN' ORDER BY FOUND_TIME DESC FETCH FIRST 5 ROWS ONLY");
                break;
            case "qualityIssueCount":
                mv.currentValue = queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE STATUS = 'OPEN'");
                mv.sampleRecords = querySafe(
                        "SELECT TABLE_NAME AS \"tableName\", ISSUE_TYPE AS \"issueType\", "
                                + "SEVERITY AS \"severity\", DESCRIPTION AS \"description\" "
                                + "FROM DG_QUALITY_ISSUE WHERE STATUS = 'OPEN' "
                                + "ORDER BY FOUND_TIME DESC FETCH FIRST 5 ROWS ONLY");
                break;
            case "securityRiskCount":
                mv.currentValue = queryForInt(
                        "SELECT COUNT(*) FROM DATA_SECURITY_RISK WHERE STATUS != 'RESOLVED'");
                mv.sampleRecords = querySafe(
                        "SELECT TITLE AS \"title\", RISK_LEVEL AS \"riskLevel\", "
                                + "TABLE_NAME AS \"tableName\", STATUS AS \"status\" "
                                + "FROM DATA_SECURITY_RISK WHERE STATUS != 'RESOLVED' "
                                + "ORDER BY DETECTED_AT DESC FETCH FIRST 5 ROWS ONLY");
                break;
            case "governanceScore":
                // 取最新治理评分快照的 TOTAL_SCORE
                Double score = queryForDouble(
                        "SELECT TOTAL_SCORE FROM DG_GOVERNANCE_SCORE_SNAPSHOT "
                                + "ORDER BY SNAPSHOT_DATE DESC, ID DESC FETCH FIRST 1 ROWS ONLY");
                mv.currentValue = score != null ? score : 0;
                mv.sampleRecords = querySafe(
                        "SELECT SNAPSHOT_DATE AS \"snapshotDate\", TOTAL_SCORE AS \"score\", "
                                + "SCORE_GRADE AS \"grade\", ORG_NAME AS \"orgName\" "
                                + "FROM DG_GOVERNANCE_SCORE_SNAPSHOT "
                                + "ORDER BY SNAPSHOT_DATE DESC FETCH FIRST 5 ROWS ONLY");
                break;
            case "tableSize":
                // 取最新快照的最大数据量
                Long size = queryForLong(
                        "SELECT MAX(NUM_ROWS) FROM DG_TABLE_GROWTH_SNAPSHOT "
                                + "WHERE SNAPSHOT_TIME = (SELECT MAX(SNAPSHOT_TIME) FROM DG_TABLE_GROWTH_SNAPSHOT)");
                mv.currentValue = size != null ? size : 0;
                mv.sampleRecords = querySafe(
                        "SELECT TABLE_NAME AS \"tableName\", NUM_ROWS AS \"numRows\", "
                                + "TO_CHAR(SNAPSHOT_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"snapshotTime\" "
                                + "FROM DG_TABLE_GROWTH_SNAPSHOT ORDER BY SNAPSHOT_TIME DESC FETCH FIRST 5 ROWS ONLY");
                break;
            case "missingFkCount":
                mv.currentValue = queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE ISSUE_TYPE = 'MISSING_FOREIGN_KEY' AND STATUS = 'OPEN'");
                mv.sampleRecords = querySafe(
                        "SELECT TABLE_NAME AS \"tableName\", DESCRIPTION AS \"description\", "
                                + "SEVERITY AS \"severity\" FROM DG_QUALITY_ISSUE "
                                + "WHERE ISSUE_TYPE = 'MISSING_FOREIGN_KEY' AND STATUS = 'OPEN' "
                                + "FETCH FIRST 5 ROWS ONLY");
                break;
            case "duplicatePkCount":
                mv.currentValue = queryForInt(
                        "SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE ISSUE_TYPE = 'DUPLICATE_KEY' AND STATUS = 'OPEN'");
                mv.sampleRecords = querySafe(
                        "SELECT TABLE_NAME AS \"tableName\", DESCRIPTION AS \"description\", "
                                + "SEVERITY AS \"severity\" FROM DG_QUALITY_ISSUE "
                                + "WHERE ISSUE_TYPE = 'DUPLICATE_KEY' AND STATUS = 'OPEN' "
                                + "FETCH FIRST 5 ROWS ONLY");
                break;
            case "lastUpdateDays":
            case "apiErrorRate":
            case "collectFailRate":
            case "standardCoverage":
            case "metaMissingRate":
            case "permExpireDays":
            case "unmaskedSensitiveCount":
            default:
                // 未实现指标不能返回 0（=“正常”），否则规则永久失效且无人察觉
                throw new DataGovernanceException("指标 [" + metric + "] 尚未实现，无法评估该规则");
        }
        return mv;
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

    private String formatValue(double value, String metric) {
        if (metric != null && (metric.contains("Rate") || metric.contains("rate") || metric.endsWith("Coverage"))) {
            return String.format("%.2f%%", value);
        }
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    // ==================== 辅助方法 ====================

    // 说明（2026-11-06）：指标查询失败时原实现返回 0/null，测试规则会显示“未命中”，
    // 指标表缺失或字段变更被完全隐藏。现改为抛出，由 test() 返回 error=true + 失败原因。
    private Integer queryForInt(String sql, Object... args) {
        try {
            Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, args);
            return cnt != null ? cnt : 0;
        } catch (Exception e) {
            throw new DataGovernanceException("指标查询失败（表可能不存在）：" + e.getMessage(), e);
        }
    }

    private Long queryForLong(String sql, Object... args) {
        try {
            Long v = jdbcTemplate.queryForObject(sql, Long.class, args);
            return v != null ? v : 0L;
        } catch (Exception e) {
            throw new DataGovernanceException("指标查询失败：" + e.getMessage(), e);
        }
    }

    private Double queryForDouble(String sql, Object... args) {
        try {
            Double v = jdbcTemplate.queryForObject(sql, Double.class, args);
            return v != null ? v : 0.0;
        } catch (Exception e) {
            throw new DataGovernanceException("指标查询失败：" + e.getMessage(), e);
        }
    }

    /**
     * 查询示例记录。
     *
     * <p>2026-11-06：原实现失败时返回空列表（log.warn），「测试规则」会展示成
     * “无示例数据”，与真实故障无法区分。现改为抛出，由 test() 统一返回 error=true + 原因。</p>
     */
    private List<Map<String, Object>> querySafe(String sql, Object... args) {
        try {
            return jdbcTemplate.queryForList(sql, args);
        } catch (Exception e) {
            throw new DataGovernanceException("示例记录查询失败：" + e.getMessage(), e);
        }
    }

    /**
     * 指标值与示例记录的载体
     */
    private static class MetricValue {
        double currentValue = 0;
        List<Map<String, Object>> sampleRecords = new ArrayList<>();
    }
}
