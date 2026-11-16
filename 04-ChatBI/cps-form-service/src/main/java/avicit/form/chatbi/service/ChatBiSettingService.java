package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiProperties;
import avicit.form.chatbi.config.ChatBiSecretCipher;
import avicit.form.chatbi.dao.ChatBiSettingDao;
import avicit.form.chatbi.entity.ChatBiSetting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运行时设置（热生效）。
 *
 * <p>指标平台参数 4 项 + 大模型参数 6 项。API Key 使用
 * {@link ChatBiSecretCipher} 加密后落库，读取时只返回掩码；接口调用时在内存中解密。</p>
 */
@Service
public class ChatBiSettingService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiSettingService.class);

    public static final String K_TIMEOUT = "metric.timeout-seconds";
    public static final String K_ALLOWED_HOSTS = "metric.allowed-hosts";
    public static final String K_SESSION_MAX = "session.max";
    public static final String K_PAGE_MAX = "page.max-size";

    public static final String K_LLM_ENABLED = "llm.enabled";
    public static final String K_LLM_BASE_URL = "llm.base-url";
    public static final String K_LLM_MODEL = "llm.model";
    public static final String K_LLM_API_KEY = "llm.api-key";
    public static final String K_LLM_TEMPERATURE = "llm.temperature";
    public static final String K_LLM_TIMEOUT = "llm.timeout-seconds";
    public static final String K_LLM_PRICE_IN = "llm.price-input-per-1k";
    public static final String K_LLM_PRICE_OUT = "llm.price-output-per-1k";

    private final ChatBiSettingDao settingDao;
    private final ChatBiProperties props;
    private final ChatBiLlmClient llmClient;

    public ChatBiSettingService(ChatBiSettingDao settingDao,
                                ChatBiProperties props,
                                ChatBiLlmClient llmClient) {
        this.settingDao = settingDao;
        this.props = props;
        this.llmClient = llmClient;
    }

    /** 启动时把库内设置应用到运行参数（库内值优先于 yml/环境变量）。 */
    @PostConstruct
    public void applyOnStartup() {
        try {
            Map<String, String> stored = loadRaw();
            if (!stored.isEmpty()) {
                applyToProps(stored);
                log.info("ChatBI settings applied from db: {}", stored.keySet());
            }
        } catch (Exception e) {
            log.warn("ChatBI settings not applied (table may be absent): {}", e.getMessage());
        }
    }

    public Map<String, Object> get() {
        Map<String, String> stored = loadRaw();
        ChatBiProperties.Llm llm = props.getLlm();

        Map<String, String> settings = new LinkedHashMap<>();
        settings.put(K_TIMEOUT, stored.containsKey(K_TIMEOUT)
                ? stored.get(K_TIMEOUT) : String.valueOf(props.getMetric().getReadTimeoutMs() / 1000));
        // Oracle 把空串存成 NULL，这里归一化为空串，避免前端输入框拿到 null
        String allowedHosts = stored.containsKey(K_ALLOWED_HOSTS)
                ? stored.get(K_ALLOWED_HOSTS) : props.getMetric().getAllowedHosts();
        settings.put(K_ALLOWED_HOSTS, nvl(allowedHosts));
        settings.put(K_SESSION_MAX, stored.containsKey(K_SESSION_MAX)
                ? stored.get(K_SESSION_MAX) : String.valueOf(props.getSession().getMaxSessions()));
        settings.put(K_PAGE_MAX, stored.containsKey(K_PAGE_MAX)
                ? stored.get(K_PAGE_MAX) : String.valueOf(props.getPage().getMaxSize()));

        settings.put(K_LLM_ENABLED, String.valueOf(llm.isEnabled()));
        settings.put(K_LLM_BASE_URL, stored.containsKey(K_LLM_BASE_URL)
                ? stored.get(K_LLM_BASE_URL) : nvl(llm.getBaseUrl()));
        settings.put(K_LLM_MODEL, stored.containsKey(K_LLM_MODEL)
                ? stored.get(K_LLM_MODEL) : nvl(llm.getModel()));
        settings.put(K_LLM_API_KEY, ChatBiSecretCipher.mask(effectiveApiKey(stored)));
        settings.put(K_LLM_TEMPERATURE, stored.containsKey(K_LLM_TEMPERATURE)
                ? stored.get(K_LLM_TEMPERATURE) : String.valueOf(llm.getTemperature()));
        settings.put(K_LLM_TIMEOUT, stored.containsKey(K_LLM_TIMEOUT)
                ? stored.get(K_LLM_TIMEOUT) : String.valueOf(llm.getTimeoutSeconds()));
        settings.put(K_LLM_PRICE_IN, stored.containsKey(K_LLM_PRICE_IN)
                ? stored.get(K_LLM_PRICE_IN) : String.valueOf(llm.getPriceInputPer1k()));
        settings.put(K_LLM_PRICE_OUT, stored.containsKey(K_LLM_PRICE_OUT)
                ? stored.get(K_LLM_PRICE_OUT) : String.valueOf(llm.getPriceOutputPer1k()));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("mockEnabled", props.getMock().isEnabled());
        payload.put("llmEnabled", llm.isEnabled());
        payload.put("llmConfigured", llm.isConfigured());
        payload.put("settings", settings);
        return payload;
    }

    public Map<String, Object> save(Map<String, String> settings, ChatBiUser user) {
        if (settings == null || settings.isEmpty()) {
            throw new IllegalArgumentException("设置内容不能为空");
        }
        Map<String, String> validated = new LinkedHashMap<>();
        boolean restartRequired = false;

        if (settings.containsKey(K_TIMEOUT)) {
            int v = parseInt(settings.get(K_TIMEOUT), K_TIMEOUT, 1, 300);
            validated.put(K_TIMEOUT, String.valueOf(v));
            if (v * 1000 != props.getMetric().getReadTimeoutMs()) {
                props.getMetric().setReadTimeoutMs(v * 1000);
                restartRequired = true;
            }
        }
        if (settings.containsKey(K_ALLOWED_HOSTS)) {
            String v = settings.get(K_ALLOWED_HOSTS) == null ? "" : settings.get(K_ALLOWED_HOSTS).trim();
            if (!v.isEmpty()) {
                for (String h : v.split(",")) {
                    String host = h.trim();
                    if (host.isEmpty() || !host.matches("^[A-Za-z0-9.-]+$")) {
                        throw new IllegalArgumentException("主机白名单格式不正确: " + host);
                    }
                }
            }
            validated.put(K_ALLOWED_HOSTS, v);
            props.getMetric().setAllowedHosts(v);
        }
        if (settings.containsKey(K_SESSION_MAX)) {
            int v = parseInt(settings.get(K_SESSION_MAX), K_SESSION_MAX, 10, 10000);
            validated.put(K_SESSION_MAX, String.valueOf(v));
            props.getSession().setMaxSessions(v);
        }
        if (settings.containsKey(K_PAGE_MAX)) {
            int v = parseInt(settings.get(K_PAGE_MAX), K_PAGE_MAX, 10, 500);
            validated.put(K_PAGE_MAX, String.valueOf(v));
            props.getPage().setMaxSize(v);
        }

        // ---------- 大模型 ----------
        if (settings.containsKey(K_LLM_ENABLED)) {
            boolean v = Boolean.parseBoolean(String.valueOf(settings.get(K_LLM_ENABLED)).trim());
            validated.put(K_LLM_ENABLED, String.valueOf(v));
            props.getLlm().setEnabled(v);
        }
        if (settings.containsKey(K_LLM_BASE_URL)) {
            String v = settings.get(K_LLM_BASE_URL) == null ? "" : settings.get(K_LLM_BASE_URL).trim();
            if (v.isEmpty() || !(v.startsWith("http://") || v.startsWith("https://"))) {
                throw new IllegalArgumentException("大模型接口地址必须以 http:// 或 https:// 开头");
            }
            if (v.length() > 500) {
                throw new IllegalArgumentException("大模型接口地址过长");
            }
            validated.put(K_LLM_BASE_URL, v);
            props.getLlm().setBaseUrl(v);
        }
        if (settings.containsKey(K_LLM_MODEL)) {
            String v = settings.get(K_LLM_MODEL) == null ? "" : settings.get(K_LLM_MODEL).trim();
            if (v.isEmpty() || v.length() > 100) {
                throw new IllegalArgumentException("模型名称不能为空且不超过 100 字符");
            }
            validated.put(K_LLM_MODEL, v);
            props.getLlm().setModel(v);
        }
        if (settings.containsKey(K_LLM_API_KEY)) {
            String v = settings.get(K_LLM_API_KEY) == null ? "" : settings.get(K_LLM_API_KEY).trim();
            // 留空 = 保持原密钥不变（前端回显的是掩码，不能当作真实值回写）
            if (!v.isEmpty() && !v.contains("****")) {
                if (v.length() > 500) {
                    throw new IllegalArgumentException("API Key 过长");
                }
                validated.put(K_LLM_API_KEY, ChatBiSecretCipher.encrypt(v));
                props.getLlm().setApiKey(v);
            }
        }
        if (settings.containsKey(K_LLM_TEMPERATURE)) {
            double v = parseDouble(settings.get(K_LLM_TEMPERATURE), K_LLM_TEMPERATURE, 0D, 2D);
            validated.put(K_LLM_TEMPERATURE, String.valueOf(v));
            props.getLlm().setTemperature(v);
        }
        if (settings.containsKey(K_LLM_TIMEOUT)) {
            int v = parseInt(settings.get(K_LLM_TIMEOUT), K_LLM_TIMEOUT, 5, 120);
            validated.put(K_LLM_TIMEOUT, String.valueOf(v));
            props.getLlm().setTimeoutSeconds(v);
        }
        if (settings.containsKey(K_LLM_PRICE_IN)) {
            double v = parseDouble(settings.get(K_LLM_PRICE_IN), K_LLM_PRICE_IN, 0D, 1000000D);
            validated.put(K_LLM_PRICE_IN, String.valueOf(v));
            props.getLlm().setPriceInputPer1k(v);
        }
        if (settings.containsKey(K_LLM_PRICE_OUT)) {
            double v = parseDouble(settings.get(K_LLM_PRICE_OUT), K_LLM_PRICE_OUT, 0D, 1000000D);
            validated.put(K_LLM_PRICE_OUT, String.valueOf(v));
            props.getLlm().setPriceOutputPer1k(v);
        }

        if (validated.isEmpty()) {
            throw new IllegalArgumentException("没有可保存的设置项");
        }

        String operator = user == null ? null : user.getUserId();
        for (Map.Entry<String, String> e : validated.entrySet()) {
            ChatBiSetting s = new ChatBiSetting();
            s.setSettingKey(e.getKey());
            s.setSettingValue(e.getValue());
            s.setUpdateBy(operator);
            settingDao.upsert(s);
        }
        log.info("ChatBI settings saved by {}: {}", operator, validated.keySet());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("saved", validated.keySet());
        r.put("restartRequired", restartRequired);
        r.put("llmConfigured", props.getLlm().isConfigured());
        return r;
    }

    /** 连通性测试：用当前配置发一条最小请求。 */
    public String testLlm() {
        if (!props.getLlm().isConfigured()) {
            throw new IllegalArgumentException("请先启用大模型并填写接口地址、模型与 API Key");
        }
        return llmClient.test();
    }

    private void applyToProps(Map<String, String> stored) {
        if (stored.containsKey(K_TIMEOUT)) {
            try {
                props.getMetric().setReadTimeoutMs(Integer.parseInt(stored.get(K_TIMEOUT)) * 1000);
            } catch (Exception ignored) {
                // 非法历史值忽略，沿用 yml
            }
        }
        if (stored.containsKey(K_ALLOWED_HOSTS)) {
            props.getMetric().setAllowedHosts(stored.get(K_ALLOWED_HOSTS));
        }
        if (stored.containsKey(K_SESSION_MAX)) {
            try {
                props.getSession().setMaxSessions(Integer.parseInt(stored.get(K_SESSION_MAX)));
            } catch (Exception ignored) {
                // 同上
            }
        }
        if (stored.containsKey(K_PAGE_MAX)) {
            try {
                props.getPage().setMaxSize(Integer.parseInt(stored.get(K_PAGE_MAX)));
            } catch (Exception ignored) {
                // 同上
            }
        }
        if (stored.containsKey(K_LLM_ENABLED)) {
            props.getLlm().setEnabled(Boolean.parseBoolean(stored.get(K_LLM_ENABLED)));
        }
        if (stored.containsKey(K_LLM_BASE_URL) && !isBlank(stored.get(K_LLM_BASE_URL))) {
            props.getLlm().setBaseUrl(stored.get(K_LLM_BASE_URL));
        }
        if (stored.containsKey(K_LLM_MODEL) && !isBlank(stored.get(K_LLM_MODEL))) {
            props.getLlm().setModel(stored.get(K_LLM_MODEL));
        }
        if (stored.containsKey(K_LLM_API_KEY) && !isBlank(stored.get(K_LLM_API_KEY))) {
            props.getLlm().setApiKey(ChatBiSecretCipher.decrypt(stored.get(K_LLM_API_KEY)));
        }
        if (stored.containsKey(K_LLM_TEMPERATURE)) {
            try {
                props.getLlm().setTemperature(Double.parseDouble(stored.get(K_LLM_TEMPERATURE)));
            } catch (Exception ignored) {
                // 同上
            }
        }
        if (stored.containsKey(K_LLM_TIMEOUT)) {
            try {
                props.getLlm().setTimeoutSeconds(Integer.parseInt(stored.get(K_LLM_TIMEOUT)));
            } catch (Exception ignored) {
                // 同上
            }
        }
        if (stored.containsKey(K_LLM_PRICE_IN)) {
            try {
                props.getLlm().setPriceInputPer1k(Double.parseDouble(stored.get(K_LLM_PRICE_IN)));
            } catch (Exception ignored) {
                // 同上
            }
        }
        if (stored.containsKey(K_LLM_PRICE_OUT)) {
            try {
                props.getLlm().setPriceOutputPer1k(Double.parseDouble(stored.get(K_LLM_PRICE_OUT)));
            } catch (Exception ignored) {
                // 同上
            }
        }
    }

    private String effectiveApiKey(Map<String, String> stored) {
        String storedKey = stored.get(K_LLM_API_KEY);
        if (storedKey != null && !storedKey.trim().isEmpty()) {
            try {
                return ChatBiSecretCipher.decrypt(storedKey);
            } catch (Exception e) {
                log.warn("ChatBI stored api key cannot be decrypted: {}", e.getMessage());
                return "";
            }
        }
        return props.getLlm().getApiKey();
    }

    private Map<String, String> loadRaw() {
        Map<String, String> map = new LinkedHashMap<>();
        List<ChatBiSetting> list = settingDao.findAll();
        for (ChatBiSetting s : list) {
            map.put(s.getSettingKey(), s.getSettingValue());
        }
        return map;
    }

    private static int parseInt(String raw, String key, int min, int max) {
        int v;
        try {
            v = Integer.parseInt(raw == null ? "" : raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " 必须是整数");
        }
        if (v < min || v > max) {
            throw new IllegalArgumentException(key + " 取值范围 " + min + "~" + max);
        }
        return v;
    }

    private static double parseDouble(String raw, String key, double min, double max) {
        double v;
        try {
            v = Double.parseDouble(raw == null ? "" : raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " 必须是数字");
        }
        if (v < min || v > max) {
            throw new IllegalArgumentException(key + " 取值范围 " + min + "~" + max);
        }
        return v;
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
