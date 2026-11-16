package avicit.form.chatbi.service;

import avicit.form.chatbi.dto.ChatTurn;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 大模型「指标匹配兜底」。
 *
 * <p>仅当规则路由无法直连时调用：把已登记的 API 指标目录交给模型，让它在目录内挑一个，
 * 返回 metricCode + confidence；随后仍由 {@link ChatBiApiExecutor} 调用指标平台 API 取数。
 * <b>不生成、不执行 SQL，也不允许模型返回目录外的指标。</b></p>
 */
@Service
public class ChatBiLlmRouter {

    private static final Logger log = LoggerFactory.getLogger(ChatBiLlmRouter.class);

    /** 单次提示词最多带多少个指标，控制 token 与延迟。 */
    private static final int MAX_CATALOG = 60;
    /** 低于该置信度视为未命中，避免模型硬猜。 */
    private static final double MIN_CONFIDENCE = 0.55D;

    private final ChatBiLlmClient llmClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiLlmRouter(ChatBiLlmClient llmClient) {
        this.llmClient = llmClient;
    }

    /** 是否具备调用条件（供调用方决定是否提示“正在辅助匹配”）。 */
    public boolean isAvailable() {
        return llmClient.isAvailable();
    }

    /** 结果结论摘要（只做文本总结，不参与取数）。 */
    public String summarize(String systemPrompt, String userPrompt) {
        if (!llmClient.isAvailable()) {
            return null;
        }
        return llmClient.chat(systemPrompt, userPrompt, "summary");
    }

    /** 未启用/调用失败/低置信度时返回 null，调用方回退到原规则候选逻辑。 */
    public Pick pick(String question, List<ChatBiSemMetric> metrics, List<ChatTurn> history) {
        if (question == null || question.trim().isEmpty() || !llmClient.isAvailable() || metrics == null) {
            return null;
        }
        List<ChatBiSemMetric> apiMetrics = new ArrayList<>();
        for (ChatBiSemMetric m : metrics) {
            if (m != null && ("API".equalsIgnoreCase(m.getSource())
                    || "SQL".equalsIgnoreCase(m.getSource()))) {
                apiMetrics.add(m);
            }
            if (apiMetrics.size() >= MAX_CATALOG) {
                break;
            }
        }
        if (apiMetrics.isEmpty()) {
            return null;
        }

        String system = "你是企业指标匹配器。只能从候选指标（API 或受控 SQL 模板）中选择一个最匹配用户问题的指标；"
                + "要结合最近对话理解指代与省略（如“那上个月呢”“这个指标”）；"
                + "不确定时必须返回 null，禁止编造指标或生成 SQL。只输出 JSON，不要输出解释文字："
                + "{\"metricCode\":\"候选中的编码\",\"confidence\":0到1之间的小数}；"
                + "无法匹配时输出 {\"metricCode\":null,\"confidence\":0}。";
        String hist = buildHistory(history);
        String user = (hist.isEmpty() ? "" : "最近对话：\n" + hist)
                + "用户问题：" + question.trim()
                + "\n候选指标（编码 | 名称 | 同义词 | 业务域 | 单位 | 典型问法）：\n"
                + buildCatalog(apiMetrics);

        try {
            String content = llmClient.chat(system, user, "metric_pick");
            JsonNode node = parseJson(content);
            String code = node.path("metricCode").asText(null);
            double confidence = node.path("confidence").asDouble(0D);
            if (code == null || code.trim().isEmpty() || confidence < MIN_CONFIDENCE) {
                log.info("ChatBI LLM router: no confident match (code={}, confidence={})", code, confidence);
                return null;
            }
            for (ChatBiSemMetric m : apiMetrics) {
                if (code.equalsIgnoreCase(m.getMetricCode())) {
                    log.info("ChatBI LLM router: hit {} ({}) confidence={}",
                            m.getMetricName(), m.getMetricCode(), confidence);
                    return new Pick(m, confidence, content);
                }
            }
            // 容忍模型返回指标名而非编码
            for (ChatBiSemMetric m : apiMetrics) {
                if (code.trim().equals(m.getMetricName())) {
                    log.info("ChatBI LLM router: hit by name {} confidence={}", code, confidence);
                    return new Pick(m, confidence, content);
                }
            }
            log.warn("ChatBI LLM router: returned code not in catalog: {}", code);
            return null;
        } catch (Exception e) {
            // 大模型故障绝不阻断问答主链路
            log.warn("ChatBI LLM router skipped: {}", e.getMessage());
            return null;
        }
    }

    /** 最近两轮“问题 + 命中指标”，用于指代消解（不传原始数据，控制 token）。 */
    private String buildHistory(List<ChatTurn> history) {
        if (history == null || history.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (ChatTurn t : history) {
            if (t == null || t.getQuestion() == null) {
                continue;
            }
            sb.append("- Q: ").append(t.getQuestion());
            if (t.getTitle() != null && !t.getTitle().equals(t.getQuestion())) {
                sb.append("；结果：").append(t.getTitle());
            }
            sb.append('\n');
            if (++n >= 2) {
                break;
            }
        }
        return sb.toString();
    }

    private String buildCatalog(List<ChatBiSemMetric> metrics) {
        StringBuilder sb = new StringBuilder();
        for (ChatBiSemMetric m : metrics) {
            sb.append("- ").append(safe(m.getMetricCode()))
                    .append(" | ").append(safe(m.getMetricName()))
                    .append(" | ").append(safe(m.getSynonyms()))
                    .append(" | ").append(safe(m.getDomain()))
                    .append(" | ").append(safe(m.getUnit()))
                    .append(" | ").append(safe(m.getSampleQuestions()))
                    .append('\n');
        }
        return sb.toString();
    }

    private JsonNode parseJson(String content) throws Exception {
        String s = content == null ? "" : content.trim();
        if (s.startsWith("```")) {
            int idx = s.indexOf('\n');
            if (idx > 0) {
                s = s.substring(idx + 1);
            }
            if (s.endsWith("```")) {
                s = s.substring(0, s.length() - 3);
            }
        }
        int start = s.indexOf('{');
        int end = s.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("大模型未返回 JSON");
        }
        return objectMapper.readTree(s.substring(start, end + 1));
    }

    private static String safe(String s) {
        if (s == null) {
            return "";
        }
        String v = s.replace('\n', ' ').replace('\r', ' ').trim();
        return v.length() > 120 ? v.substring(0, 120) : v;
    }

    /** 命中结果。 */
    public static class Pick {
        private final ChatBiSemMetric metric;
        private final double score;
        private final String raw;

        public Pick(ChatBiSemMetric metric, double score, String raw) {
            this.metric = metric;
            this.score = score;
            this.raw = raw;
        }

        public ChatBiSemMetric getMetric() { return metric; }
        public double getScore() { return score; }
        public String getRaw() { return raw; }
    }
}
