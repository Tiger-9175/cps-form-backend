package avicit.form.chatbi.service;

import avicit.form.chatbi.config.ChatBiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容协议客户端（/chat/completions）。
 *
 * <p>只用于「指标匹配兜底」与连通性测试，不生成、不执行 SQL。
 * 每次调用按当前设置创建 RestTemplate，使超时/地址修改无需重启。</p>
 */
@Service
public class ChatBiLlmClient {

    private static final Logger log = LoggerFactory.getLogger(ChatBiLlmClient.class);
    private static final int CONNECT_TIMEOUT_MS = 5000;

    private final ChatBiProperties props;
    private final ChatBiLlmUsageService usageService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiLlmClient(ChatBiProperties props, ChatBiLlmUsageService usageService) {
        this.props = props;
        this.usageService = usageService;
    }

    /** 开关 + 地址 + 密钥齐全才可用。 */
    public boolean isAvailable() {
        return props.getLlm().isConfigured();
    }

    /** 连通性测试：最小请求，返回模型原文。 */
    public String test() {
        return chatWithUsage("你是连通性测试助手。", "只回复 OK", "test").getContent();
    }

    public String chat(String systemPrompt, String userPrompt) {
        return chatWithUsage(systemPrompt, userPrompt, "general").getContent();
    }

    public String chat(String systemPrompt, String userPrompt, String purpose) {
        return chatWithUsage(systemPrompt, userPrompt, purpose).getContent();
    }

    /** 调用并回传 usage；主模型失败时按配置切换 fallback。 */
    public LlmReply chatWithUsage(String systemPrompt, String userPrompt, String purpose) {
        ChatBiProperties.Llm cfg = props.getLlm();
        try {
            return callOnce(cfg, cfg.getModel(), systemPrompt, userPrompt, purpose);
        } catch (RuntimeException primary) {
            String fallback = cfg.getFallbackModel();
            if (fallback == null || fallback.trim().isEmpty()
                    || fallback.trim().equalsIgnoreCase(cfg.getModel())) {
                throw primary;
            }
            log.warn("ChatBI LLM primary model failed, fallback to {}: {}",
                    fallback, primary.getMessage());
            try {
                return callOnce(cfg, fallback.trim(), systemPrompt, userPrompt, purpose);
            } catch (RuntimeException second) {
                second.addSuppressed(primary);
                throw second;
            }
        }
    }

    /** 单次模型调用；失败也记一条用量，便于成本核算与故障排查。 */
    private LlmReply callOnce(ChatBiProperties.Llm cfg, String model,
                               String systemPrompt, String userPrompt, String purpose) {
        if (!cfg.isConfigured()) {
            throw new IllegalStateException("大模型未启用或未配置 API Key");
        }
        String url = completionsUrl(cfg.getBaseUrl());
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT_MS);
        factory.setReadTimeout(Math.max(5, cfg.getTimeoutSeconds()) * 1000);
        RestTemplate restTemplate = new RestTemplate(factory);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + cfg.getApiKey().trim());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", cfg.getTemperature());
        body.put("stream", Boolean.FALSE);
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("system", systemPrompt));
        messages.add(message("user", userPrompt));
        body.put("messages", messages);

        long start = System.currentTimeMillis();
        try {
            ResponseEntity<byte[]> resp = restTemplate.postForEntity(
                    url, new HttpEntity<>(body, headers), byte[].class);
            byte[] bytes = resp.getBody();
            if (bytes == null || bytes.length == 0) {
                throw new IllegalStateException("大模型返回为空");
            }
            String text = new String(bytes, charsetOf(resp.getHeaders().getContentType()));
            JsonNode root = objectMapper.readTree(text);
            JsonNode error = root.get("error");
            if (error != null) {
                throw new IllegalStateException("大模型返回错误: "
                        + error.path("message").asText(error.toString()));
            }
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.asText().trim().isEmpty()) {
                throw new IllegalStateException("大模型返回内容为空");
            }
            JsonNode usage = root.path("usage");
            long promptTokens = firstLong(usage, "prompt_tokens", "input_tokens");
            long completionTokens = firstLong(usage, "completion_tokens", "output_tokens");
            long totalTokens = usage.path("total_tokens").asLong(0L);
            if (totalTokens <= 0) {
                totalTokens = promptTokens + completionTokens;
            }
            model = root.path("model").asText(model);
            long latency = System.currentTimeMillis() - start;
            usageService.record(purpose, model, promptTokens, completionTokens,
                    totalTokens, latency, true, null);
            return new LlmReply(content.asText(), model, promptTokens, completionTokens, totalTokens);
        } catch (IllegalStateException e) {
            usageService.record(purpose, model, 0, 0, 0,
                    System.currentTimeMillis() - start, false, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.warn("ChatBI LLM call failed: {}", e.getMessage());
            usageService.record(purpose, model, 0, 0, 0,
                    System.currentTimeMillis() - start, false, safeMessage(e));
            throw new IllegalStateException("大模型调用失败: " + safeMessage(e), e);
        }
    }

    private static long firstLong(JsonNode node, String... fields) {
        for (String field : fields) {
            JsonNode v = node.path(field);
            if (!v.isMissingNode() && !v.isNull()) {
                return v.asLong(0L);
            }
        }
        return 0L;
    }

    /** 一次调用的返回内容与 token 用量。 */
    public static class LlmReply {
        private final String content;
        private final String model;
        private final long promptTokens;
        private final long completionTokens;
        private final long totalTokens;

        public LlmReply(String content, String model, long promptTokens, long completionTokens, long totalTokens) {
            this.content = content;
            this.model = model;
            this.promptTokens = promptTokens;
            this.completionTokens = completionTokens;
            this.totalTokens = totalTokens;
        }

        public String getContent() { return content; }
        public String getModel() { return model; }
        public long getPromptTokens() { return promptTokens; }
        public long getCompletionTokens() { return completionTokens; }
        public long getTotalTokens() { return totalTokens; }
    }

    private static Map<String, String> message(String role, String content) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    private static String completionsUrl(String baseUrl) {
        String base = baseUrl == null ? "" : baseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        return base + "/chat/completions";
    }

    private static Charset charsetOf(MediaType contentType) {
        if (contentType != null && contentType.getCharset() != null) {
            return contentType.getCharset();
        }
        return StandardCharsets.UTF_8;
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            return e.getClass().getSimpleName();
        }
        return msg.length() > 300 ? msg.substring(0, 300) : msg;
    }
}
