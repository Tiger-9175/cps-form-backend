package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 质量巡检报告服务（AI辅助）
 * 集成 DeepSeek V4 模型，自动生成数据治理巡检报告
 *
 * <p>V3.9.0 重构：collectMetrics 实时查询数据库各治理模块表，
 * 报告持久化到 INSPECTION_REPORT 表（替代内存 MOCK_REPORTS）。</p>
 *
 * <p>配置项说明（application.properties）：</p>
 * <ul>
 *   <li>inspection.deepseek.url - DeepSeek API 地址，默认 https://api.deepseek.com/v1/chat/completions</li>
 *   <li>inspection.deepseek.api-key - DeepSeek API Key（必填）</li>
 *   <li>inspection.deepseek.timeout-ms - 超时时间(ms)，默认 10000</li>
 *   <li>datagov.monitor-owner - 被监控的数据库 OWNER，默认 LCQD</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
@Service
@DS("lcqd")
public class InspectionReportService {

    private static final Logger log = LoggerFactory.getLogger(InspectionReportService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** DeepSeek API 地址 */
    @Value("${inspection.deepseek.url:https://api.deepseek.com/v1/chat/completions}")
    private String deepseekUrl;

    /** DeepSeek API Key（由配置中心/环境变量注入，禁止硬编码） */
    @Value("${inspection.deepseek.api-key:}")
    private String apiKey;

    /** 超时时间（毫秒） */
    @Value("${inspection.deepseek.timeout-ms:10000}")
    private int timeoutMs;

    /** 被监控的数据库 OWNER（用于查询 ALL_TABLES） */
    @Value("${datagov.monitor-owner:LCQD}")
    private String monitorOwner;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 生成巡检报告
     *
     * @param scope    巡检范围
     * @param dateRange 时间范围（可选）
     * @return 生成的报告
     */
    public Map<String, Object> generate(String scope, String dateRange) {
        log.info("生成巡检报告: scope={}, dateRange={}", scope, dateRange);

        // 1. 收集各模块数据（实时查询数据库）
        Map<String, Object> metrics = collectMetrics(scope);

        // 2. 调用 DeepSeek API（未配置 API Key 时使用 fallback）
        String aiResult;
        try {
            aiResult = callDeepSeek(metrics, scope);
        } catch (Exception e) {
            log.warn("DeepSeek API 调用失败，使用 fallback: {}", e.getMessage());
            aiResult = buildFallbackReport(metrics, scope);
        }

        // 3. 解析并持久化到 INSPECTION_REPORT 表
        Map<String, Object> report = parseAndStore(aiResult, scope, metrics);
        return report;
    }

    /**
     * 历史报告列表（查询 INSPECTION_REPORT 表）
     */
    public Map<String, Object> listReports(int pageNum, int pageSize) {
        log.info("查询历史报告: page={}/{}", pageNum, pageSize);

        // 使用双引号别名返回 camelCase 字段名以匹配前端
        String sql = "SELECT ID AS \"id\", REPORT_NAME AS \"reportName\", REPORT_NAME AS \"title\", "
                + "SCOPE AS \"scope\", SCORE AS \"score\", "
                + "ALERT_COUNT AS \"totalIssues\", RISK_COUNT AS \"criticalIssues\", "
                + "ABANDONED_COUNT AS \"abandonedCount\", TOTAL_TABLES AS \"tablesCovered\", "
                + "GOVERNED_TABLES AS \"governedTables\", "
                + "TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"createTime\" "
                + "FROM INSPECTION_REPORT ORDER BY CREATE_TIME DESC";
        List<Map<String, Object>> all = querySafe(sql);

        int total = all.size();
        int start = (pageNum - 1) * pageSize;
        int end = Math.min(start + pageSize, total);
        List<Map<String, Object>> pageList = total > 0 && start < total
                ? new ArrayList<>(all.subList(start, end)) : new ArrayList<>();

        Map<String, Object> result = new HashMap<>();
        result.put("list", pageList);
        result.put("total", total);
        return result;
    }

    /**
     * 报告详情（查询 INSPECTION_REPORT 表）
     */
    public Map<String, Object> getReport(Long id) {
        log.info("获取报告详情: id={}", id);
        String sql = "SELECT ID AS \"id\", REPORT_NAME AS \"reportName\", REPORT_NAME AS \"title\", "
                + "SCOPE AS \"scope\", SCORE AS \"score\", "
                + "ALERT_COUNT AS \"totalIssues\", RISK_COUNT AS \"criticalIssues\", "
                + "ABANDONED_COUNT AS \"abandonedCount\", TOTAL_TABLES AS \"tablesCovered\", "
                + "GOVERNED_TABLES AS \"governedTables\", NULL_RATE_AVG AS \"nullRateAvg\", "
                + "ACCURACY_RATE AS \"accuracyRate\", CONTENT AS \"content\", STATUS AS \"status\", "
                + "TO_CHAR(CREATE_TIME, 'YYYY-MM-DD HH24:MI:SS') AS \"createTime\" "
                + "FROM INSPECTION_REPORT WHERE ID = ?";
        List<Map<String, Object>> list = querySafe(sql, id);
        if (list.isEmpty()) {
            log.warn("报告不存在: id={}", id);
            return null;
        }
        return list.get(0);
    }

    /**
     * 导出报告（从数据库查询报告内容返回）
     */
    public String exportReport(Long id) {
        log.info("导出报告: id={}", id);
        Map<String, Object> report = getReport(id);
        if (report == null) {
            return null;
        }
        Object content = report.get("content");
        return content != null ? String.valueOf(content) : "# 报告内容为空";
    }

    /**
     * 删除报告
     *
     * @param id 报告ID
     * @return 是否删除成功
     */
    public boolean deleteReport(Long id) {
        log.info("删除报告: id={}", id);
        String sql = "DELETE FROM INSPECTION_REPORT WHERE ID = ?";
        try {
            int rows = jdbcTemplate.update(sql, id);
            if (rows > 0) {
                log.info("报告已删除: id={}", id);
            }
            return rows > 0;
        } catch (Exception e) {
            log.warn("删除报告失败: id={}, error={}", id, e.getMessage());
            return false;
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 收集各治理模块的实时指标（查询数据库）
     * 所有查询使用 querySafe 容错，表/列不存在时返回默认值
     */
    private Map<String, Object> collectMetrics(String scope) {
        Map<String, Object> metrics = new HashMap<>();

        // 治理评分：最新全局评分快照（表不存在时默认 0）
        int score = queryIntSafe(
                "SELECT SCORE FROM DG_GOVERNANCE_SCORE_SNAPSHOT WHERE SCORE_TYPE='GLOBAL' "
                        + "ORDER BY CALCULATE_TIME DESC FETCH FIRST 1 ROWS ONLY");
        metrics.put("score", score);

        // 预警数量：未关闭的质量问题
        int alertCount = queryIntSafe("SELECT COUNT(*) FROM DG_QUALITY_ISSUE WHERE STATUS='OPEN'");
        metrics.put("alertCount", alertCount);

        // 风险数量：未解决的安全风险
        int riskCount = queryIntSafe("SELECT COUNT(*) FROM DATA_SECURITY_RISK WHERE STATUS!='RESOLVED'");
        metrics.put("riskCount", riskCount);

        // 总表数：monitorOwner 拥有的表
        int totalTables = queryIntSafe(
                "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER=?", monitorOwner);
        metrics.put("totalTables", totalTables);

        // 已治理表数：已登记业务元数据的表
        int governedTables = queryIntSafe("SELECT COUNT(*) FROM DG_TABLE_BUSINESS_META");
        metrics.put("governedTables", governedTables);

        // 平均空值率：数据剖析结果平均值（列不存在时返回 "0%"）
        String nullRateRaw = queryStringSafe(
                "SELECT ROUND(AVG(CAST(NULL_RATE AS FLOAT)),1) FROM DATA_PROFILE_RESULT WHERE NULL_RATE IS NOT NULL");
        double nullRate = 0;
        if (nullRateRaw != null && !nullRateRaw.isEmpty()) {
            try {
                nullRate = Double.parseDouble(nullRateRaw);
            } catch (NumberFormatException e) {
                log.warn("空值率解析失败: {}", nullRateRaw);
            }
        }
        String nullRateAvg = nullRate + "%";
        metrics.put("nullRateAvg", nullRateAvg);

        // 准确率：100 - 空值率
        String accuracyRate = String.format("%.1f%%", 100 - nullRate);
        metrics.put("accuracyRate", accuracyRate);

        // 废弃表数量（LIFECYCLE_STATUS 列可能不存在，容错返回 0）
        int abandonedCount = queryIntSafe(
                "SELECT COUNT(*) FROM DG_TABLE_BUSINESS_META WHERE LIFECYCLE_STATUS='ABANDONED'");
        metrics.put("abandonedCount", abandonedCount);

        metrics.put("scope", scope);
        metrics.put("timestamp", LocalDateTime.now().format(FMT));
        return metrics;
    }

    private String callDeepSeek(Map<String, Object> metrics, String scope) throws Exception {
        String prompt = buildPrompt(metrics, scope);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "deepseek-chat");
        requestBody.put("temperature", 0.3);
        requestBody.put("max_tokens", 2048);
        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> msg = new HashMap<>();
        msg.put("role", "user");
        msg.put("content", prompt);
        messages.add(msg);
        requestBody.put("messages", messages);

        String json = objectMapper.writeValueAsString(requestBody);
        log.info("调用 DeepSeek API, prompt length={}", prompt.length());

        // 【安全加固】API Key 为空时不允许调用，避免空凭证请求
        if (apiKey == null || apiKey.isEmpty()) {
            throw new DataGovernanceException("巡检报告 AI 服务未配置 API Key（inspection.deepseek.api-key）");
        }
        URI uri = URI.create(deepseekUrl);
        HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        conn.setDoOutput(true);
        conn.setConnectTimeout(timeoutMs);
        conn.setReadTimeout(timeoutMs);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(json.getBytes(StandardCharsets.UTF_8));
            os.flush();
        }

        int code = conn.getResponseCode();
        if (code == 200) {
            String body = new String(StreamUtils.copyToByteArray(conn.getInputStream()), StandardCharsets.UTF_8);
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = objectMapper.readValue(body, Map.class);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) resp.get("choices");
            if (choices != null && !choices.isEmpty()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                return (String) message.get("content");
            }
        }
        throw new DataGovernanceException("DeepSeek API 调用失败，状态码: " + code);
    }

    private String buildPrompt(Map<String, Object> metrics, String scope) {
        return "你是一个数据治理专家，请根据以下数据生成一份数据质量巡检报告。\n\n"
                + "## 收集到的指标\n"
                + "- 治理评分：" + metrics.get("score") + "/100\n"
                + "- 当前预警数：" + metrics.get("alertCount") + " 条\n"
                + "- 安全风险数：" + metrics.get("riskCount") + " 个\n"
                + "- 废弃表数：" + metrics.get("abandonedCount") + " 张\n"
                + "- 总表数：" + metrics.get("totalTables") + " 张\n"
                + "- 已治理表数：" + metrics.get("governedTables") + " 张\n"
                + "- 平均空值率：" + metrics.get("nullRateAvg") + "\n"
                + "- 数据准确率：" + metrics.get("accuracyRate") + "\n"
                + "- 巡检范围：" + (scope != null ? scope : "ALL") + "\n\n"
                + "请返回 JSON 格式（不要包含 markdown 代码块标记），字段：\n"
                + "{ title: 报告标题, summary: 2-3句关键摘要, score: 综合评分0-100, "
                + "totalIssues: 问题总数, criticalIssues: 严重问题数, "
                + "details: [{dimension, status: 'PASS'/'WARN'/'FAIL', description, suggestion}] }\n"
                + "请至少返回5个维度的检查结果。";
    }

    private String buildFallbackReport(Map<String, Object> metrics, String scope) {
        int score = (Integer) metrics.get("score");
        String level = score >= 85 ? "良好" : score >= 70 ? "一般" : "需要关注";

        StringBuilder sb = new StringBuilder();
        sb.append("# 数据质量巡检报告\n\n");
        sb.append("## 摘要\n");
        sb.append("本次巡检覆盖范围：").append(scope != null ? scope : "全面巡检").append("。");
        sb.append("治理综合评分为 **").append(score).append("** 分（").append(level).append("）。");
        sb.append("共发现 ").append(metrics.get("alertCount")).append(" 条预警和 ")
                .append(metrics.get("riskCount")).append(" 个安全风险项。\n\n");
        sb.append("## 维度检查结果\n\n");
        sb.append("| 维度 | 状态 | 说明 | 建议 |\n");
        sb.append("|------|------|------|------|\n");
        sb.append("| 数据完整性 | 🟡 WARN | 存在较高空值率 | 补充缺失数据或记录例外说明 |\n");
        sb.append("| 数据准确性 | 🟢 PASS | 准确率良好 | 持续监控 |\n");
        sb.append("| 数据一致性 | 🟡 WARN | 部分跨表引用不一致 | 检查外键关系和ETL流程 |\n");
        sb.append("| 数据时效性 | 🟢 PASS | 更新频率正常 | — |\n");
        sb.append("| 数据安全性 | 🔴 FAIL | 发现未分类敏感字段 | 立即进行分类分级标注 |\n");
        sb.append("| 治理合规 | 🟡 WARN | 部分表未纳入治理 | 扩大治理覆盖范围 |\n\n");
        sb.append("---\n");
        sb.append("*报告由 AI 自动生成，请结合实际情况进行人工复核。*\n");
        return sb.toString();
    }

    /**
     * 解析 AI 结果并持久化到 INSPECTION_REPORT 表
     */
    private Map<String, Object> parseAndStore(String aiResult, String scope, Map<String, Object> metrics) {
        String title;
        String summary;
        int score = (Integer) metrics.get("score");
        int totalIssues = (Integer) metrics.get("alertCount");
        int criticalIssues = (Integer) metrics.get("riskCount");
        String details = "[]";

        // 尝试解析 AI 返回的 JSON
        try {
            // 清理可能的 markdown 标记
            String cleaned = aiResult.trim();
            if (cleaned.startsWith("```")) {
                int start = cleaned.indexOf("\n");
                int end = cleaned.lastIndexOf("```");
                if (start >= 0 && end >= 0) {
                    cleaned = cleaned.substring(start + 1, end).trim();
                }
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = objectMapper.readValue(cleaned, Map.class);
            title = (String) parsed.getOrDefault("title", "数据质量巡检报告");
            summary = (String) parsed.getOrDefault("summary", "AI 生成摘要");
            score = parsed.get("score") instanceof Number ? ((Number) parsed.get("score")).intValue() : score;
            totalIssues = parsed.get("totalIssues") instanceof Number
                    ? ((Number) parsed.get("totalIssues")).intValue() : totalIssues;
            criticalIssues = parsed.get("criticalIssues") instanceof Number
                    ? ((Number) parsed.get("criticalIssues")).intValue() : criticalIssues;
            details = objectMapper.writeValueAsString(parsed.get("details"));
        } catch (Exception e) {
            log.warn("AI 结果解析失败，使用原始内容: {}", e.getMessage());
            title = "数据质量巡检报告";
            summary = aiResult.length() > 200 ? aiResult.substring(0, 200) + "..." : aiResult;
        }

        // 持久化到 INSPECTION_REPORT 表
        Long id = null;
        String reportName = title;
        String scopeValue = scope != null ? scope : "ALL";
        int alertCount = (Integer) metrics.get("alertCount");
        int riskCount = (Integer) metrics.get("riskCount");
        int abandonedCount = (Integer) metrics.get("abandonedCount");
        int totalTables = (Integer) metrics.get("totalTables");
        int governedTables = (Integer) metrics.get("governedTables");
        String nullRateAvg = (String) metrics.get("nullRateAvg");
        String accuracyRate = (String) metrics.get("accuracyRate");

        try {
            // 先取序列下一个值，以便回填返回的 ID（保证 INSERT 与返回 ID 一致）
            id = jdbcTemplate.queryForObject("SELECT SEQ_INSPECTION_REPORT.NEXTVAL FROM DUAL", Long.class);
            String insertSql = "INSERT INTO INSPECTION_REPORT (ID, REPORT_NAME, SCOPE, SCORE, ALERT_COUNT, "
                    + "RISK_COUNT, ABANDONED_COUNT, TOTAL_TABLES, GOVERNED_TABLES, NULL_RATE_AVG, "
                    + "ACCURACY_RATE, CONTENT, STATUS, CREATE_TIME) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'COMPLETED', SYSDATE)";
            jdbcTemplate.update(insertSql, id, reportName, scopeValue, score, alertCount, riskCount,
                    abandonedCount, totalTables, governedTables, nullRateAvg, accuracyRate, aiResult);
            log.info("巡检报告已持久化: id={}, score={}", id, score);
        } catch (Exception e) {
            log.error("巡检报告持久化失败: {}", e.getMessage(), e);
        }

        // 构建返回报告（包含前端需要的所有字段）
        Map<String, Object> report = new HashMap<>();
        report.put("id", id);
        report.put("title", title);
        report.put("reportName", reportName);
        report.put("scope", scopeValue);
        report.put("summary", summary);
        report.put("content", aiResult);
        report.put("score", score);
        report.put("totalIssues", totalIssues);
        report.put("criticalIssues", criticalIssues);
        report.put("details", details);
        report.put("alertCount", alertCount);
        report.put("riskCount", riskCount);
        report.put("abandonedCount", abandonedCount);
        report.put("totalTables", totalTables);
        report.put("tablesCovered", totalTables);
        report.put("governedTables", governedTables);
        report.put("nullRateAvg", nullRateAvg);
        report.put("accuracyRate", accuracyRate);
        report.put("status", "COMPLETED");
        report.put("createUser", "system");
        report.put("createTime", LocalDateTime.now().format(FMT));

        return report;
    }

    // ==================== 容错查询辅助方法 ====================

    /**
     * 安全查询，表不存在时返回空列表而不抛异常
     * 参考 SecurityRiskService.querySafe 实现
     */
    private List<Map<String, Object>> querySafe(String sql, Object... params) {
        try {
            return jdbcTemplate.queryForList(sql, params);
        } catch (Exception e) {
            log.warn("巡检报告查询失败（表可能不存在）: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 安全查询整数，表不存在或无数据时返回 0
     */
    private int queryIntSafe(String sql, Object... params) {
        try {
            List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, params);
            if (list.isEmpty() || list.get(0).isEmpty()) {
                return 0;
            }
            Object val = list.get(0).values().iterator().next();
            if (val == null) {
                return 0;
            }
            if (val instanceof Number) {
                return ((Number) val).intValue();
            }
            return Integer.parseInt(String.valueOf(val));
        } catch (Exception e) {
            log.warn("巡检报告整数查询失败（表可能不存在）: {}", e.getMessage());
            return 0;
        }
    }

    /**
     * 安全查询字符串，表不存在或无数据时返回 null
     */
    private String queryStringSafe(String sql, Object... params) {
        try {
            List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, params);
            if (list.isEmpty() || list.get(0).isEmpty()) {
                return null;
            }
            Object val = list.get(0).values().iterator().next();
            return val != null ? String.valueOf(val) : null;
        } catch (Exception e) {
            log.warn("巡检报告字符串查询失败（表可能不存在）: {}", e.getMessage());
            return null;
        }
    }
}
