package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiLlmContext;
import avicit.form.chatbi.dao.ChatBiRouteLogDao;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 路由日志：失败不影响主链路，仅用于评测和运营。 */
@Service
public class ChatBiRouteLogService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiRouteLogService.class);

    private final ChatBiRouteLogDao dao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiRouteLogService(ChatBiRouteLogDao dao) {
        this.dao = dao;
    }

    public void log(String sessionId, String question,
                    List<ChatBiAskResult.MetricCandidate> candidates,
                    String selectedMetric, Double confidence,
                    String hitMode, boolean needClarify) {
        log(sessionId, question, null, candidates, selectedMetric, confidence, hitMode, needClarify);
    }

    public void log(String sessionId, String question,
                    List<ChatBiSemMetric> recalled,
                    List<ChatBiAskResult.MetricCandidate> candidates,
                    String selectedMetric, Double confidence,
                    String hitMode, boolean needClarify) {
        try {
            List<Map<String, Object>> recallList = new ArrayList<>();
            if (recalled != null) {
                for (ChatBiSemMetric m : recalled) {
                    if (m == null) {
                        continue;
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("metricCode", m.getMetricCode());
                    item.put("metricName", m.getMetricName());
                    item.put("domain", m.getDomain());
                    recallList.add(item);
                }
            }
            String recallJson = objectMapper.writeValueAsString(recallList);
            String candidatesJson = objectMapper.writeValueAsString(candidates);
            String selected = selectedMetric;
            if (selected == null && candidates != null && !candidates.isEmpty()) {
                selected = candidates.get(0).getMetricCode();
            }
            dao.insert(sessionId, ChatBiLlmContext.getUserId(), question,
                    recallJson, candidatesJson, selected, confidence, hitMode,
                    needClarify ? "Y" : "N");
        } catch (Exception e) {
            log.warn("ChatBI route log skipped: {}", e.getMessage());
        }
    }
}
