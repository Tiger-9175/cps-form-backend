package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiLlmContext;
import avicit.form.chatbi.config.ChatBiProperties;
import avicit.form.chatbi.dao.ChatBiLlmUsageDao;
import avicit.form.chatbi.entity.ChatBiLlmUsage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 大模型调用用量记录与统计（按用户隔离）。 */
@Service
public class ChatBiLlmUsageService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiLlmUsageService.class);

    private final ChatBiLlmUsageDao usageDao;
    private final ChatBiProperties props;

    public ChatBiLlmUsageService(ChatBiLlmUsageDao usageDao, ChatBiProperties props) {
        this.usageDao = usageDao;
        this.props = props;
    }

    public void record(String purpose, String model,
                       long promptTokens, long completionTokens, long totalTokens,
                       long latencyMs, boolean success, String error) {
        try {
            ChatBiLlmUsage u = new ChatBiLlmUsage();
            u.setUserId(ChatBiLlmContext.getUserId());
            u.setConversationId(ChatBiLlmContext.getConversationId());
            u.setPurpose(purpose == null ? "general" : purpose);
            u.setModel(model);
            String pv = props.getLlm().getPromptVersion();
            u.setPromptVersion(pv == null || pv.trim().isEmpty() ? "v1" : pv.trim());
            u.setPromptTokens(Math.max(0L, promptTokens));
            u.setCompletionTokens(Math.max(0L, completionTokens));
            u.setTotalTokens(totalTokens > 0 ? totalTokens
                    : Math.max(0L, promptTokens) + Math.max(0L, completionTokens));
            double priceIn = props.getLlm().getPriceInputPer1k();
            double priceOut = props.getLlm().getPriceOutputPer1k();
            double cost = u.getPromptTokens() / 1000.0 * priceIn
                    + u.getCompletionTokens() / 1000.0 * priceOut;
            u.setCost(Math.round(cost * 1_000_000D) / 1_000_000D);
            u.setLatencyMs(Math.max(0L, latencyMs));
            u.setSuccess(success ? "Y" : "N");
            u.setErrorMsg(error == null ? null : (error.length() > 500 ? error.substring(0, 500) : error));
            usageDao.insert(u);
        } catch (Exception e) {
            // 统计失败不影响问答主链路
            log.warn("ChatBI LLM usage record failed: {}", e.getMessage());
        }
    }

    public Map<String, Object> stats(String userId, int days, int limit) {
        int d = Math.min(Math.max(days, 1), 90);
        int n = Math.min(Math.max(limit, 1), 200);
        Map<String, Object> total = usageDao.stats(userId, d);
        List<Map<String, Object>> byPurpose = usageDao.byPurpose(userId, d);
        List<Map<String, Object>> byDay = usageDao.byDay(userId, d);
        List<Map<String, Object>> byPromptVersion = usageDao.byPromptVersion(userId, d);
        List<ChatBiLlmUsage> recent = usageDao.recent(userId, n);

        Map<String, Object> payload = new LinkedHashMap<>();
        if (total != null) {
            payload.putAll(total);
        }
        payload.put("days", d);
        payload.put("byPurpose", byPurpose);
        payload.put("byDay", byDay);
        payload.put("byPromptVersion", byPromptVersion);
        payload.put("recent", recent);
        return payload;
    }
}
