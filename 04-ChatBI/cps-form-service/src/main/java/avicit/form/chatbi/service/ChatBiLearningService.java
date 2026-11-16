package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiRouteLogDao;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** P2 未命中治理：聚类未命中问题，给出召回建议，支持人工补别名。 */
@Service
public class ChatBiLearningService {

    private final ChatBiRouteLogDao routeLogDao;
    private final ChatBiMetricRecallService recallService;
    private final ChatBiMetricSemanticService semanticService;

    public ChatBiLearningService(ChatBiRouteLogDao routeLogDao,
                                 ChatBiMetricRecallService recallService,
                                 ChatBiMetricSemanticService semanticService) {
        this.routeLogDao = routeLogDao;
        this.recallService = recallService;
        this.semanticService = semanticService;
    }

    public List<Map<String, Object>> unmatched(int days, int limit) {
        int d = Math.min(Math.max(days, 1), 30);
        int n = Math.min(Math.max(limit, 1), 200);
        List<Map<String, Object>> rows = routeLogDao.findUnmatched(d, n);
        for (Map<String, Object> row : rows) {
            String question = row.get("question") == null ? "" : String.valueOf(row.get("question"));
            List<Map<String, Object>> suggestions = new ArrayList<>();
            for (ChatBiSemMetric m : recallService.recall(question, 3)) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("metricCode", m.getMetricCode());
                item.put("metricName", m.getMetricName());
                item.put("domain", m.getDomain());
                suggestions.add(item);
            }
            row.put("suggestions", suggestions);
        }
        return rows;
    }

    public void addAlias(String metricCode, String alias, String user) {
        semanticService.addAlias(metricCode, alias, "LEARNING", user);
    }
}
