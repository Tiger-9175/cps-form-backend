package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiMetricCardDao;
import avicit.form.chatbi.dao.ChatBiMetricQualityDao;
import avicit.form.chatbi.dao.ChatBiMetricVersionDao;
import avicit.form.chatbi.dao.ChatBiSemMetricDao;
import avicit.form.chatbi.entity.ChatBiMetricVersion;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 指标血缘与质量：自动推断来源/字段/版本，并支持手动跑一次质量检查。 */
@Service
public class ChatBiMetricQualityService {

    private static final Pattern FROM_TABLE = Pattern.compile(
            "\\bFROM\\s+([A-Za-z0-9_$.]+)", Pattern.CASE_INSENSITIVE);

    private final ChatBiSemMetricDao metricDao;
    private final ChatBiMetricVersionDao versionDao;
    private final ChatBiMetricCardDao cardDao;
    private final ChatBiMetricQualityDao qualityDao;
    private final ChatBiApiExecutor apiExecutor;
    private final ChatBiSqlExecutor sqlExecutor;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiMetricQualityService(ChatBiSemMetricDao metricDao,
                                      ChatBiMetricVersionDao versionDao,
                                      ChatBiMetricCardDao cardDao,
                                      ChatBiMetricQualityDao qualityDao,
                                      ChatBiApiExecutor apiExecutor,
                                      ChatBiSqlExecutor sqlExecutor) {
        this.metricDao = metricDao;
        this.versionDao = versionDao;
        this.cardDao = cardDao;
        this.qualityDao = qualityDao;
        this.apiExecutor = apiExecutor;
        this.sqlExecutor = sqlExecutor;
    }

    public Map<String, Object> quality(String metricName) {
        ChatBiSemMetric metric = requireMetric(metricName);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("metricCode", metric.getMetricCode());
        data.put("metricName", metric.getMetricName());
        data.put("latest", qualityDao.latest(metric.getMetricCode()));
        data.put("history", qualityDao.history(metric.getMetricCode(), 20));
        data.put("lineage", lineage(metricName));
        data.put("summary", qualityDao.summary());
        return data;
    }

    public Map<String, Object> lineage(String metricName) {
        ChatBiSemMetric metric = requireMetric(metricName);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("metricCode", metric.getMetricCode());
        data.put("metricName", metric.getMetricName());
        data.put("sourceType", metric.getSource());
        data.put("source", sourceName(metric));
        data.put("owner", metric.getDataOwner());
        data.put("freshness", metric.getFreshness());
        data.put("timeField", metric.getTimeField());
        data.put("granularity", metric.getGranularity());
        data.put("fields", cardDao.findFieldsByMetric(metric.getMetricCode()));
        data.put("version", latestApprovedVersion(metric.getMetricName()));
        data.put("upstream", upstreamFields(metric));
        return data;
    }

    public Map<String, Object> check(String metricName, ChatBiUser user) {
        ChatBiSemMetric metric = requireMetric(metricName);
        long start = System.currentTimeMillis();
        String status = "PASS";
        String message = null;
        long rowCount = 0;
        long columnCount = 0;
        double nullRate = 0D;
        List<String> columns = new ArrayList<>();
        try {
            ChatBiApiExecutor.ApiOutcome outcome;
            if ("API".equalsIgnoreCase(metric.getSource())) {
                outcome = apiExecutor.executeAt(metric, YearMonth.now().toString());
            } else if ("SQL".equalsIgnoreCase(metric.getSource())) {
                outcome = sqlExecutor.execute(metric);
            } else {
                throw new IllegalArgumentException("指标来源未接入: " + metric.getSource());
            }
            columns = outcome.columns;
            rowCount = outcome.rows.size();
            columnCount = columns.size();
            long nulls = 0;
            long cells = 0;
            for (List<Object> row : outcome.rows) {
                for (Object value : row) {
                    cells++;
                    if (value == null || String.valueOf(value).trim().isEmpty()) {
                        nulls++;
                    }
                }
            }
            nullRate = cells == 0 ? 0D : Math.round(nulls * 10000D / cells) / 100D;
            if (rowCount == 0) {
                message = "查询成功但返回 0 行";
            }
        } catch (Exception e) {
            status = "FAIL";
            message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
        long latency = System.currentTimeMillis() - start;
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("columns", columns);
        detail.put("rowCount", rowCount);
        detail.put("nullRate", nullRate);
        String detailJson = null;
        try {
            detailJson = objectMapper.writeValueAsString(detail);
        } catch (Exception ignored) {
            // detail 只用于辅助排查
        }
        qualityDao.insert(metric.getMetricCode(), status, rowCount, columnCount,
                nullRate, latency, truncate(message, 1000), detailJson,
                user == null ? null : user.getUserId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("metricCode", metric.getMetricCode());
        data.put("status", status);
        data.put("rowCount", rowCount);
        data.put("columnCount", columnCount);
        data.put("nullRate", nullRate);
        data.put("latencyMs", latency);
        data.put("message", message);
        data.put("columns", columns);
        return data;
    }

    public List<Map<String, Object>> summary() {
        return qualityDao.summary();
    }

    private ChatBiSemMetric requireMetric(String metricName) {
        ChatBiSemMetric metric = metricDao.findByName(metricName);
        if (metric == null) {
            throw new IllegalArgumentException("指标不存在: " + metricName);
        }
        return metric;
    }

    private String sourceName(ChatBiSemMetric metric) {
        if ("API".equalsIgnoreCase(metric.getSource())) {
            try {
                URI uri = URI.create(metric.getEndpoint());
                return uri.getHost() == null ? metric.getEndpoint() : uri.getHost() + uri.getPath();
            } catch (Exception e) {
                return metric.getEndpoint();
            }
        }
        Matcher m = FROM_TABLE.matcher(metric.getExpr() == null ? "" : metric.getExpr());
        return m.find() ? m.group(1) : metric.getDatasource();
    }

    private List<Map<String, Object>> upstreamFields(ChatBiSemMetric metric) {
        List<Map<String, Object>> fields = cardDao.findFieldsByMetric(metric.getMetricCode());
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> field : fields) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("field", field.get("fieldName"));
            item.put("role", field.get("role"));
            item.put("type", field.get("fieldType"));
            out.add(item);
        }
        return out;
    }

    private Map<String, Object> latestApprovedVersion(String metricName) {
        List<ChatBiMetricVersion> versions = versionDao.findByMetricName(metricName);
        ChatBiMetricVersion latest = null;
        for (ChatBiMetricVersion v : versions) {
            if (v != null && "APPROVED".equalsIgnoreCase(v.getStatus())
                    && (latest == null || (v.getVersionNo() != null
                    && latest.getVersionNo() != null && v.getVersionNo() > latest.getVersionNo()))) {
                latest = v;
            }
        }
        if (latest == null) {
            return null;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("versionNo", latest.getVersionNo());
        data.put("approverName", latest.getApproverName());
        data.put("approveTime", latest.getApproveTime());
        return data;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
