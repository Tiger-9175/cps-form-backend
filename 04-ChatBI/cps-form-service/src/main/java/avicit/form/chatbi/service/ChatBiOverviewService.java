package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiFeedbackDao;
import avicit.form.chatbi.dao.ChatBiRouteLogDao;
import avicit.form.chatbi.dao.ChatBiSuggestionDao;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 管理端概览聚合：使用情况 + 语义资产 + 看板沉淀（不含任何表扫描）。 */
@Service
public class ChatBiOverviewService {

    private final ChatBiAuditService auditService;
    private final ChatBiSemanticCacheService cache;
    private final ChatBiBoardService boardService;
    private final ChatBiSuggestionDao suggestionDao;
    private final ChatBiFeedbackDao feedbackDao;
    private final ChatBiRouteLogDao routeLogDao;
    private final ChatBiLlmUsageService llmUsageService;
    private final ChatBiOpsAlertService opsAlertService;

    public ChatBiOverviewService(ChatBiAuditService auditService,
                                 ChatBiSemanticCacheService cache,
                                 ChatBiBoardService boardService,
                                 ChatBiSuggestionDao suggestionDao,
                                 ChatBiFeedbackDao feedbackDao,
                                 ChatBiRouteLogDao routeLogDao,
                                 ChatBiLlmUsageService llmUsageService,
                                 ChatBiOpsAlertService opsAlertService) {
        this.auditService = auditService;
        this.cache = cache;
        this.boardService = boardService;
        this.suggestionDao = suggestionDao;
        this.feedbackDao = feedbackDao;
        this.routeLogDao = routeLogDao;
        this.llmUsageService = llmUsageService;
        this.opsAlertService = opsAlertService;
    }

    public Map<String, Object> overview(ChatBiUser user) {
        Map<String, Object> usage = auditService.stats();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("usage", usage);

        Map<String, Object> governance = new LinkedHashMap<>();
        governance.put("metricCount", cache.getMetrics().size());
        governance.put("apiCount", cache.getApis().size());
        governance.put("suggestionCount", suggestionDao.count());
        // 兼容旧前端字段；本期不建语义关系表
        governance.put("relationCount", 0);
        payload.put("governance", governance);

        Map<String, Object> quality = new LinkedHashMap<>(feedbackDao.stats());
        int goldenActive = feedbackDao.goldenActiveCount();
        quality.put("goldenActive", goldenActive);
        payload.put("quality", quality);

        // 路由质量
        Map<String, Object> routing = new LinkedHashMap<>(routeLogDao.stats(1));
        double routeTotal = num(routing.get("total"));
        routing.put("noMatchRate", rate(routing.get("noMatch"), routeTotal));
        routing.put("directRate", rate(routing.get("direct"), routeTotal));
        routing.put("trend", routeLogDao.trend(7));
        routing.put("topMetrics", routeLogDao.topMetrics(7, 10));
        payload.put("routing", routing);

        // 金句只取最近一次运行统计
        Map<String, Object> golden = new LinkedHashMap<>(feedbackDao.goldenRunStats());
        double goldenTotal = num(golden.get("activeTotal"));
        double goldenPassed = num(golden.get("passed"));
        golden.put("passRate", goldenTotal <= 0 ? 0D
                : Math.round(goldenPassed * 1000D / goldenTotal) / 10D);
        payload.put("golden", golden);

        // LLM 成本/调用量（当前用户近一天）
        Map<String, Object> llm = new LinkedHashMap<>(llmUsageService.stats(user.getUserId(), 1, 5));
        payload.put("llm", llm);

        List<Map<String, Object>> opsAlerts = new ArrayList<>();
        double successRate = num(usage.get("successRate"));
        double p95 = num(usage.get("p95DurationMs"));
        double badOpen = num(quality.get("open")) + num(quality.get("processing"));
        if (num(usage.get("todayCount")) > 0 && successRate < 90D) {
            addAlert(opsAlerts, "SUCCESS_RATE", "问答成功率低于 90%：" + successRate + "%", "HIGH");
        }
        if (p95 > 5000D) {
            addAlert(opsAlerts, "P95_LATENCY", "P95 超过 5 秒：" + Math.round(p95) + "ms", "HIGH");
        }
        if (badOpen > 10D) {
            addAlert(opsAlerts, "BAD_CASE_BACKLOG", "Bad Case 待处理超过 10 条：" + (int) badOpen + " 条", "MEDIUM");
        }
        if (goldenActive == 0) {
            addAlert(opsAlerts, "GOLDEN_EMPTY", "没有已激活的金句回归用例", "MEDIUM");
        }
        if (routeTotal > 0 && num(routing.get("noMatchRate")) > 10D) {
            addAlert(opsAlerts, "ROUTE_NO_MATCH", "路由未命中率超过 10%：" + routing.get("noMatchRate") + "%", "HIGH");
        }
        if (goldenTotal > 0 && num(golden.get("passRate")) < 95D) {
            addAlert(opsAlerts, "GOLDEN_PASS_RATE", "金句通过率低于 95%：" + golden.get("passRate") + "%", "HIGH");
        }
        if (num(llm.get("cost")) > 0D && num(llm.get("calls")) > 200D) {
            addAlert(opsAlerts, "LLM_COST", "近一天 LLM 调用超过 200 次，请关注成本", "MEDIUM");
        }
        List<Map<String, Object>> visibleAlerts = opsAlertService.visible(opsAlerts);
        List<String> warnings = new ArrayList<>();
        for (Map<String, Object> a : visibleAlerts) {
            warnings.add(String.valueOf(a.get("message")));
        }
        payload.put("opsAlerts", visibleAlerts);
        payload.put("opsWarnings", warnings);

        payload.put("boards", boardService.counts(user.getUserId()));
        return payload;
    }

    public Map<String, Object> alerts(ChatBiUser user) {
        Map<String, Object> data = new LinkedHashMap<>();
        Map<String, Object> overview = overview(user);
        data.put("warnings", overview.get("opsWarnings"));
        data.put("alerts", overview.get("opsAlerts"));
        data.put("routing", overview.get("routing"));
        data.put("golden", overview.get("golden"));
        data.put("quality", overview.get("quality"));
        data.put("llm", overview.get("llm"));
        return data;
    }

    private static void addAlert(List<Map<String, Object>> alerts, String code,
                                 String message, String level) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("code", code);
        item.put("message", message);
        item.put("level", level);
        alerts.add(item);
    }

    private static double rate(Object value, double total) {
        if (total <= 0D) {
            return 0D;
        }
        return Math.round(num(value) * 1000D / total) / 10D;
    }

    private static double num(Object v) {
        return v instanceof Number ? ((Number) v).doubleValue() : 0D;
    }
}
