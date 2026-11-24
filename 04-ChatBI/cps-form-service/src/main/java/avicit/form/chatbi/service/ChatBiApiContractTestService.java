package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiApiSnapshotDao;
import avicit.form.chatbi.dao.ChatBiSemMetricDao;
import avicit.form.chatbi.dao.ChatBiSourceContractDao;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import avicit.form.chatbi.entity.ChatBiSourceContract;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** API 契约测试：执行一次指标 API，比较契约字段与真实返回字段。 */
@Service
public class ChatBiApiContractTestService {

    private final ChatBiSourceContractDao contractDao;
    private final ChatBiSemMetricDao metricDao;
    private final ChatBiApiExecutor apiExecutor;
    private final ChatBiApiSnapshotDao snapshotDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiApiContractTestService(ChatBiSourceContractDao contractDao,
                                        ChatBiSemMetricDao metricDao,
                                        ChatBiApiExecutor apiExecutor,
                                        ChatBiApiSnapshotDao snapshotDao) {
        this.contractDao = contractDao;
        this.metricDao = metricDao;
        this.apiExecutor = apiExecutor;
        this.snapshotDao = snapshotDao;
    }

    public Map<String, Object> run(Long contractId, ChatBiUser user) {
        ChatBiSourceContract contract = contractDao.findById(contractId);
        if (contract == null) {
            throw new IllegalArgumentException("契约不存在: " + contractId);
        }
        if (!"API".equalsIgnoreCase(contract.getSourceType())) {
            throw new IllegalArgumentException("只有 API 契约支持该测试");
        }
        ChatBiSemMetric metric = metricDao.findByCode(contract.getSourceRef());
        if (metric == null) {
            metric = metricDao.findByName(contract.getSourceName());
        }
        if (metric == null) {
            return save(contract, "FAIL", new ArrayList<>(), new ArrayList<>(),
                    new ArrayList<>(), new ArrayList<>(), 0, 0,
                    "指标不存在: " + contract.getSourceRef(), user);
        }

        long start = System.currentTimeMillis();
        List<String> actual = new ArrayList<>();
        List<List<Object>> rows = new ArrayList<>();
        String message = null;
        String status = "PASS";
        try {
            ChatBiApiExecutor.ApiOutcome outcome =
                    apiExecutor.executeAt(metric, YearMonth.now().toString());
            actual = outcome.columns == null ? new ArrayList<>() : outcome.columns;
            rows = outcome.rows == null ? new ArrayList<>() : outcome.rows;
            List<String> expected = expectedColumns(contract.getResponseSchema());
            List<String> missing = new ArrayList<>(expected);
            missing.removeAll(actual);
            List<String> extra = new ArrayList<>(actual);
            extra.removeAll(expected);
            if (expected.isEmpty()) {
                status = "FAIL";
                message = "契约未声明响应字段";
            } else if (!missing.isEmpty() || !extra.isEmpty()) {
                status = "DRIFT";
                message = "字段漂移：缺少 " + missing + "，新增 " + extra;
            } else {
                message = "契约字段与真实返回一致";
            }
        } catch (Exception e) {
            status = "FAIL";
            message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
        return save(contract, status, actual, rows, null, null,
                rows.size(), System.currentTimeMillis() - start, message, user);
    }

    public Map<String, Object> runAll(ChatBiUser user) {
        int passed = 0;
        int drift = 0;
        int failed = 0;
        List<Map<String, Object>> details = new ArrayList<>();
        for (ChatBiSourceContract contract : contractDao.findAll("API")) {
            try {
                Map<String, Object> result = run(contract.getId(), user);
                details.add(result);
                String status = String.valueOf(result.get("status"));
                if ("PASS".equals(status)) {
                    passed++;
                } else if ("DRIFT".equals(status)) {
                    drift++;
                } else {
                    failed++;
                }
            } catch (Exception e) {
                failed++;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("sourceRef", contract.getSourceRef());
                item.put("status", "FAIL");
                item.put("message", e.getMessage());
                details.add(item);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", details.size());
        result.put("passed", passed);
        result.put("drift", drift);
        result.put("failed", failed);
        result.put("details", details);
        return result;
    }

    public Map<String, Object> latest(String sourceRef) {
        return snapshotDao.latest(sourceRef);
    }

    public List<Map<String, Object>> history(String sourceRef, int limit) {
        return snapshotDao.history(sourceRef, Math.min(Math.max(limit, 1), 100));
    }

    public List<Map<String, Object>> summary() {
        return snapshotDao.summary();
    }

    private Map<String, Object> save(ChatBiSourceContract contract, String status,
                                     List<String> columns, List<List<Object>> rows,
                                     List<String> missing, List<String> extra,
                                     long rowCount, long latency, String message,
                                     ChatBiUser user) {
        String columnsJson = json(columns);
        List<List<Object>> sample = rows.subList(0, Math.min(3, rows.size()));
        String sampleJson = json(sample);
        String hash = hash(columns);
        snapshotDao.insert(contract.getId(), contract.getSourceRef(), status, hash,
                columnsJson, sampleJson, rowCount, latency, truncate(message, 2000),
                user == null ? null : user.getUserId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sourceRef", contract.getSourceRef());
        data.put("status", status);
        data.put("schemaHash", hash);
        data.put("columns", columns);
        data.put("sampleRows", sample);
        data.put("rowCount", rowCount);
        data.put("latencyMs", latency);
        data.put("message", message);
        return data;
    }

    private List<String> expectedColumns(String responseSchema) {
        List<String> columns = new ArrayList<>();
        if (responseSchema == null || responseSchema.trim().isEmpty()) {
            return columns;
        }
        try {
            JsonNode root = objectMapper.readTree(responseSchema);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    String name = node.path("name").asText(null);
                    if (name != null && !name.trim().isEmpty()) {
                        columns.add(name);
                    }
                }
            }
        } catch (Exception ignored) {
            // 契约校验阶段已经校验 JSON，这里失败按空字段处理
        }
        return columns;
    }

    private String hash(List<String> columns) {
        try {
            List<String> sorted = new ArrayList<>(new LinkedHashSet<>(columns));
            Collections.sort(sorted);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(String.join("|", sorted).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "[]";
        }
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
