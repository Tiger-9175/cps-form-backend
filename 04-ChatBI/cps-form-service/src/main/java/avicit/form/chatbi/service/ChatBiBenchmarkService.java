package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiBenchmarkDao;
import avicit.form.chatbi.dao.ChatBiFeedbackDao;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.dto.ChatBiGoldenCase;
import avicit.form.chatbi.entity.ChatBiBenchmarkCase;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** 统一 Benchmark：用例管理、金句导入、运行与分类统计。 */
@Service
public class ChatBiBenchmarkService {

    private final ChatBiBenchmarkDao dao;
    private final ChatBiFeedbackDao feedbackDao;
    private final ChatBiAskFacade askFacade;

    public ChatBiBenchmarkService(ChatBiBenchmarkDao dao,
                                  ChatBiFeedbackDao feedbackDao,
                                  ChatBiAskFacade askFacade) {
        this.dao = dao;
        this.feedbackDao = feedbackDao;
        this.askFacade = askFacade;
    }

    public List<ChatBiBenchmarkCase> list(String category) {
        return dao.findCases(category);
    }

    public ChatBiBenchmarkCase save(ChatBiBenchmarkCase item) {
        if (item == null || isBlank(item.getQuestion())) {
            throw new IllegalArgumentException("Benchmark 问题不能为空");
        }
        if (isBlank(item.getCategory())) {
            item.setCategory("MANUAL");
        }
        if (isBlank(item.getEnabled())) {
            item.setEnabled("Y");
        }
        if (isBlank(item.getDifficulty())) {
            item.setDifficulty("NORMAL");
        }
        if (isBlank(item.getSource())) {
            item.setSource("MANUAL");
        }
        item.setQuestion(item.getQuestion().trim());
        item.setCategory(item.getCategory().trim().toUpperCase(Locale.ROOT));
        item.setEnabled("N".equalsIgnoreCase(item.getEnabled()) ? "N" : "Y");
        dao.insertCase(item);
        return item;
    }

    public void delete(Long id) {
        dao.deleteCase(id);
    }

    public Map<String, Object> seedGoldens() {
        int inserted = 0;
        int skipped = 0;
        for (ChatBiGoldenCase g : feedbackDao.findGoldenCases(200)) {
            if (g == null || isBlank(g.getQuestion())) {
                continue;
            }
            if (dao.findByQuestion(g.getQuestion().trim()) != null) {
                skipped++;
                continue;
            }
            ChatBiBenchmarkCase item = new ChatBiBenchmarkCase();
            item.setQuestion(g.getQuestion().trim());
            item.setCategory("GOLDEN");
            item.setDifficulty("NORMAL");
            item.setExpectedRows(g.getExpectedRows());
            item.setExpectedColumns(g.getExpectedColumns());
            item.setSetupQuestion(g.getSetupQuestions());
            item.setSource("GOLDEN");
            item.setEnabled("Y");
            item.setOwner(g.getCreatedBy());
            dao.insertCase(item);
            inserted++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("inserted", inserted);
        result.put("skipped", skipped);
        return result;
    }

    public Map<String, Object> runAll(ChatBiUser user, String category, int limit) {
        String batchId = "bench-" + System.currentTimeMillis();
        List<ChatBiBenchmarkCase> cases = dao.findCases(category);
        int total = 0;
        int passed = 0;
        List<Map<String, Object>> details = new ArrayList<>();
        for (ChatBiBenchmarkCase item : cases) {
            if (!"Y".equalsIgnoreCase(item.getEnabled())) {
                continue;
            }
            if (total >= Math.max(1, Math.min(limit, 300))) {
                break;
            }
            total++;
            Map<String, Object> result = run(item, user, batchId);
            details.add(result);
            if ("PASS".equals(result.get("status"))) {
                passed++;
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("batchId", batchId);
        data.put("total", total);
        data.put("passed", passed);
        data.put("failed", total - passed);
        data.put("passRate", total == 0 ? 0D
                : Math.round(passed * 1000D / total) / 10D);
        data.put("details", details);
        data.put("categories", dao.categorySummary());
        return data;
    }

    public List<Map<String, Object>> runs(String batchId, int limit) {
        return dao.findRuns(batchId, Math.min(Math.max(limit, 1), 500));
    }

    public List<Map<String, Object>> summary() {
        return dao.categorySummary();
    }

    private Map<String, Object> run(ChatBiBenchmarkCase item, ChatBiUser user, String batchId) {
        long start = System.currentTimeMillis();
        String status = "PASS";
        String message = null;
        ChatBiAskResult last = null;
        String sessionId = "bench-" + item.getId() + "-" + UUID.randomUUID().toString().replace("-", "");
        try {
            if (!isBlank(item.getSetupQuestion())) {
                // 金句里的 Setup 可能是多个问题，用 | 分隔
                for (String setup : item.getSetupQuestion().split("\\|")) {
                    if (!isBlank(setup)) {
                        askFacade.ask(setup.trim(), sessionId, user,
                                new ChatBiAskFacade.Listener() {
                                }, false);
                    }
                }
            }
            last = askFacade.ask(item.getQuestion(), sessionId, user,
                    new ChatBiAskFacade.Listener() {
                    }, false);
            boolean expectNone = "NONE".equalsIgnoreCase(item.getExpectedMetric());
            if (expectNone) {
                if (last != null && !isBlank(last.getMetricCode())) {
                    status = "FAIL";
                    message = "期望未命中，实际命中 " + last.getMetricCode();
                }
            } else if (last == null || !last.isSuccess()) {
                status = "FAIL";
                message = last == null ? "无返回" : last.getError();
            } else {
                message = compare(item, last);
                if (message != null) {
                    status = "FAIL";
                }
            }
        } catch (Exception e) {
            status = "FAIL";
            message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
        long elapsed = System.currentTimeMillis() - start;
        String actualMetric = last == null ? null : last.getMetricCode();
        long actualRows = last == null ? 0 : last.getRowCount();
        String actualColumns = last == null || last.getColumns() == null
                ? null : String.join("|", last.getColumns());
        dao.insertRun(batchId, item.getId(), item.getQuestion(), status,
                actualMetric, actualRows, actualColumns, truncate(message, 2000), elapsed);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("caseId", item.getId());
        data.put("question", item.getQuestion());
        data.put("category", item.getCategory());
        data.put("status", status);
        data.put("actualMetric", actualMetric);
        data.put("actualRows", actualRows);
        data.put("actualColumns", actualColumns);
        data.put("message", message);
        data.put("elapsedMs", elapsed);
        return data;
    }

    private String compare(ChatBiBenchmarkCase item, ChatBiAskResult result) {
        List<String> errors = new ArrayList<>();
        if (!isBlank(item.getExpectedMetric())) {
            String expected = item.getExpectedMetric().trim();
            if ("NONE".equalsIgnoreCase(expected)) {
                if (!isBlank(result.getMetricCode())) {
                    errors.add("期望未命中，实际命中 " + result.getMetricCode());
                }
            } else {
                String actual = (result.getMetricCode() == null ? "" : result.getMetricCode())
                        + " " + (result.getMetricName() == null ? "" : result.getMetricName());
                if (!actual.toUpperCase(Locale.ROOT).contains(expected.toUpperCase(Locale.ROOT))) {
                    errors.add("指标期望 " + expected + "，实际 " + actual.trim());
                }
            }
        }
        if (!isBlank(item.getExpectedRows()) && !rowsMatch(result.getRowCount(), item.getExpectedRows())) {
            errors.add("行数期望 " + item.getExpectedRows() + "，实际 " + result.getRowCount());
        }
        if (!isBlank(item.getExpectedColumns())) {
            List<String> actual = result.getColumns() == null
                    ? new ArrayList<>() : result.getColumns();
            for (String col : item.getExpectedColumns().split("[|/、,，]")) {
                String expected = col.trim();
                if (expected.isEmpty()) {
                    continue;
                }
                boolean found = false;
                for (String a : actual) {
                    if (a != null && (a.equals(expected)
                            || a.contains(expected) || expected.contains(a))) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    errors.add("缺少列 " + expected);
                }
            }
        }
        return errors.isEmpty() ? null : String.join("；", errors);
    }

    private boolean rowsMatch(long actual, String expected) {
        String value = expected.trim();
        if (value.startsWith(">=")) {
            return actual >= parse(value.substring(2));
        }
        if (value.startsWith(">")) {
            return actual > parse(value.substring(1));
        }
        if (value.startsWith("<=")) {
            return actual <= parse(value.substring(2));
        }
        return actual == parse(value);
    }

    private long parse(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (Exception e) {
            return Long.MIN_VALUE;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
