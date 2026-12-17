package avicit.form.chatbi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 智能问数运行参数（chatbi.*），按 profile 覆盖。 */
@Component
@ConfigurationProperties(prefix = "chatbi")
public class ChatBiProperties {

    private Metric metric = new Metric();
    private Session session = new Session();
    private Page page = new Page();
    private Mock mock = new Mock();
    private Llm llm = new Llm();
    private Admin admin = new Admin();
    private Governance governance = new Governance();
    private Sql sql = new Sql();

    public Sql getSql() { return sql; }
    public void setSql(Sql sql) { this.sql = sql; }

    public Admin getAdmin() { return admin; }
    public void setAdmin(Admin admin) { this.admin = admin; }

    public Governance getGovernance() { return governance; }
    public void setGovernance(Governance governance) { this.governance = governance; }

    public Metric getMetric() { return metric; }
    public void setMetric(Metric metric) { this.metric = metric; }

    public Session getSession() { return session; }
    public void setSession(Session session) { this.session = session; }

    public Page getPage() { return page; }
    public void setPage(Page page) { this.page = page; }

    public Mock getMock() { return mock; }
    public void setMock(Mock mock) { this.mock = mock; }

    public Llm getLlm() { return llm; }
    public void setLlm(Llm llm) { this.llm = llm; }

    public static class Metric {
        private int connectTimeoutMs = 5000;
        private int readTimeoutMs = 30000;
        private long maxResponseBytes = 5 * 1024 * 1024L;
        /** 逗号分隔的主机白名单；空 = 不限制（生产建议配置）。 */
        private String allowedHosts = "";

        public int getConnectTimeoutMs() { return connectTimeoutMs; }
        public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }

        public int getReadTimeoutMs() { return readTimeoutMs; }
        public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }

        public long getMaxResponseBytes() { return maxResponseBytes; }
        public void setMaxResponseBytes(long maxResponseBytes) { this.maxResponseBytes = maxResponseBytes; }

        public String getAllowedHosts() { return allowedHosts; }
        public void setAllowedHosts(String allowedHosts) { this.allowedHosts = allowedHosts; }
    }

    public static class Session {
        private int maxSessions = 500;
        private int historyTurns = 3;
        private int apiCachePerSession = 8;

        public int getMaxSessions() { return maxSessions; }
        public void setMaxSessions(int maxSessions) { this.maxSessions = maxSessions; }

        public int getHistoryTurns() { return historyTurns; }
        public void setHistoryTurns(int historyTurns) { this.historyTurns = historyTurns; }

        public int getApiCachePerSession() { return apiCachePerSession; }
        public void setApiCachePerSession(int apiCachePerSession) { this.apiCachePerSession = apiCachePerSession; }
    }

    /** 管理接口管理员名单；空=只要求登录，配置后按逗号分隔校验。 */
    public static class Admin {
        private String users = "";

        public String getUsers() { return users; }
        public void setUsers(String users) { this.users = users; }
    }

    /** 发布治理门禁；默认关闭，试点域应开启 owner 必填。 */
    public static class Governance {
        private boolean requireOwner = false;

        public boolean isRequireOwner() { return requireOwner; }
        public void setRequireOwner(boolean requireOwner) { this.requireOwner = requireOwner; }
    }

    /** SQL 模板执行 / 配置页试运行配置。 */
    public static class Sql {
        /** 问数执行 SQL 超时（秒）。 */
        private int queryTimeoutSeconds = 10;
        /** 指标配置页 SQL 试运行超时（秒）；大表聚合试运行可能超过 10 秒。 */
        private int previewTimeoutSeconds = 60;

        public int getQueryTimeoutSeconds() { return queryTimeoutSeconds; }
        public void setQueryTimeoutSeconds(int queryTimeoutSeconds) { this.queryTimeoutSeconds = queryTimeoutSeconds; }

        public int getPreviewTimeoutSeconds() { return previewTimeoutSeconds; }
        public void setPreviewTimeoutSeconds(int previewTimeoutSeconds) { this.previewTimeoutSeconds = previewTimeoutSeconds; }
    }

    public static class Page {
        private int maxSize = 200;

        public int getMaxSize() { return maxSize; }
        public void setMaxSize(int maxSize) { this.maxSize = maxSize; }
    }

    public static class Mock {
        private boolean enabled = false;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    /**
     * 大模型配置（OpenAI 兼容协议）。
     *
     * <p>只用于「指标匹配兜底」：在规则路由无法直连时，从已登记指标中挑选最匹配的一个；
     * 不生成、不执行 SQL，数据仍只来自指标平台 API。</p>
     */
    public static class Llm {
        private boolean enabled = false;
        private String baseUrl = "https://api.openai.com/v1";
        private String model = "gpt-4o-mini";
        /** Prompt 版本，写入用量表，便于回滚与对比。 */
        private String promptVersion = "v1";
        /** 主模型调用失败时的备用模型；空=不重试。 */
        private String fallbackModel = "";
        private String apiKey = "";
        private double temperature = 0.1D;
        private int timeoutSeconds = 30;
        /** 每千输入 token 价格（币种由部署方约定，默认 0 表示不计价）。 */
        private double priceInputPer1k = 0D;
        /** 每千输出 token 价格。 */
        private double priceOutputPer1k = 0D;

        /** 是否具备可用条件（开关 + 地址 + 密钥）。 */
        public boolean isConfigured() {
            return enabled
                    && baseUrl != null && !baseUrl.trim().isEmpty()
                    && apiKey != null && !apiKey.trim().isEmpty();
        }

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }

        public String getPromptVersion() { return promptVersion; }
        public void setPromptVersion(String promptVersion) { this.promptVersion = promptVersion; }

        public String getFallbackModel() { return fallbackModel; }
        public void setFallbackModel(String fallbackModel) { this.fallbackModel = fallbackModel; }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }

        public int getTimeoutSeconds() { return timeoutSeconds; }
        public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }

        public double getPriceInputPer1k() { return priceInputPer1k; }
        public void setPriceInputPer1k(double priceInputPer1k) { this.priceInputPer1k = priceInputPer1k; }

        public double getPriceOutputPer1k() { return priceOutputPer1k; }
        public void setPriceOutputPer1k(double priceOutputPer1k) { this.priceOutputPer1k = priceOutputPer1k; }
    }
}
