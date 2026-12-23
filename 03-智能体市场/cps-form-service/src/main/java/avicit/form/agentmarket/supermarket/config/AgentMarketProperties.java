package avicit.form.agentmarket.supermarket.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 智能体超市配置。
 *
 * <p>应用目录由数据库维护。本类提供身份服务、网关与容量采集的随包默认值。</p>
 *
 * @author cps5-dev
 */
@Component
@ConfigurationProperties(prefix = "cps.agent-market-runtime")
public class AgentMarketProperties {

    private static final Logger logger = LoggerFactory.getLogger(AgentMarketProperties.class);

    /** 与 cps-oidc 共享的票据签名密钥；为空表示免密整体关闭，所有应用退回普通入口。 */
    @Value("${CPS_AGENT_MARKET_SECRET:}")
    private String trustSecret = "";

    /** cps-oidc 对外地址，例如 http://168.168.9.3:18081 */
    private String idpBaseUrl = "http://168.168.9.3:18081";

    /** 票据 iss，必须与 IdP 的 sso.cps_issuer 一致。 */
    private String cpsIssuer = "cps5";

    /** 票据 aud，必须与 IdP 的 sso.audience 一致。 */
    private String audience = "cps-oidc";

    /** 启动事务有效期（秒），必须小于 IdP 的 begin_ttl。 */
    private int transactionTtlSeconds = 120;

    /** 票据有效期（秒），必须小于 IdP 的 ticket_ttl。 */
    private int ticketTtlSeconds = 60;

    /**
     * 免密下发方式。
     * post  = 严格流程（begin→confirm→redeem→finish），有浏览器绑定，但需要回跳页带登录态；
     * direct= 直达流程（CPS 签票 → 新窗口一跳进应用），不做浏览器绑定，IdP 需开 sso.allow_direct。
     */
    private String ssoMode = "direct";

    /** 专用于 CF 调音台试点的 HTTPS 源地址，空值表示未启用。 */
    private String cfTtsPilotOrigin = "";

    /**
     * 共享工具（auth-type=none）是否必须配了网关才允许上架。
     *
     * <p>生产建议 true。这类卡本身没有登录能力，走网关才有受控入口；
     * 只把 enabled 打开、忘了配 gateway-origin，用户就能绕过网关直连旧端口，
     * 等于访问控制形同虚设——这种错误在启动期拦住，比上线后被人发现好。
     *
     * <p>本地联调需要直接打开（不起网关），所以默认 false。
     */
    private boolean requireGatewayForShared = false;

    /** 容量与繁忙提示配置；enabled=false 时整套逻辑不启动，接口也不会被调用。 */
    private Capacity capacity = new Capacity();

    @PostConstruct
    public void validate() {
        if (!"direct".equalsIgnoreCase(ssoMode) && !"post".equalsIgnoreCase(ssoMode)) {
            throw new IllegalStateException("sso-mode 必须为 direct 或 post");
        }
        validateCapacity();
    }

    private void validateCapacity() {
        Capacity cap = capacity;
        if (cap == null || !cap.enabled) {
            return;
        }
        if (cap.busyPercent <= 0 || cap.fullPercent > 100 || cap.busyPercent >= cap.fullPercent) {
            throw new IllegalStateException("capacity 阈值不合法：需满足 0 < busy-percent < full-percent <= 100");
        }
        if (cap.safetyRatioPercent <= 0 || cap.safetyRatioPercent > 100) {
            throw new IllegalStateException("capacity.safety-ratio-percent 必须在 1~100 之间");
        }
        if (cap.monitorIntervalSeconds < 5) {
            throw new IllegalStateException("capacity.monitor-interval-seconds 不得小于 5，避免把模型压垮");
        }
        Set<String> modelNames = new HashSet<>();
        for (ModelMetric metric : cap.models) {
            if (isBlank(metric.getName()) || isBlank(metric.getMetricsUrl())) {
                throw new IllegalStateException("capacity.models 存在空的 name 或 metrics-url");
            }
            if (!modelNames.add(metric.getName())) {
                throw new IllegalStateException("capacity.models 存在重复 name：" + metric.getName());
            }
            URI uri = URI.create(metric.getMetricsUrl());
            if (uri.getHost() == null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))) {
                throw new IllegalStateException("capacity.models[" + metric.getName() + "] 的 metrics-url 必须是 http(s) 绝对地址");
            }
        }
        logger.info("容量监控已开启：{} 个模型指标源，阈值 {}%/{}/{}%", modelNames.size(),
                cap.getBusyPercent(), "已满", cap.getFullPercent());
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public String getTrustSecret() {
        return trustSecret;
    }

    public void setTrustSecret(String trustSecret) {
        this.trustSecret = trustSecret;
    }

    public String getIdpBaseUrl() {
        return idpBaseUrl;
    }

    public void setIdpBaseUrl(String idpBaseUrl) {
        this.idpBaseUrl = idpBaseUrl;
    }

    public String getCpsIssuer() {
        return cpsIssuer;
    }

    public void setCpsIssuer(String cpsIssuer) {
        this.cpsIssuer = cpsIssuer;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public int getTransactionTtlSeconds() {
        return transactionTtlSeconds;
    }

    public void setTransactionTtlSeconds(int transactionTtlSeconds) {
        this.transactionTtlSeconds = transactionTtlSeconds;
    }

    public int getTicketTtlSeconds() {
        return ticketTtlSeconds;
    }

    public void setTicketTtlSeconds(int ticketTtlSeconds) {
        this.ticketTtlSeconds = ticketTtlSeconds;
    }

    public String getSsoMode() {
        return ssoMode;
    }

    public void setSsoMode(String ssoMode) {
        this.ssoMode = ssoMode;
    }

    public String getCfTtsPilotOrigin() {
        return cfTtsPilotOrigin;
    }

    public void setCfTtsPilotOrigin(String cfTtsPilotOrigin) {
        this.cfTtsPilotOrigin = cfTtsPilotOrigin == null ? "" : cfTtsPilotOrigin.trim();
    }

    public String gatewayOrigin(MarketItem item) {
        return isLegacyCfTtsGateway(item) ? cfTtsPilotOrigin : item.getGatewayOrigin();
    }

    public boolean isLegacyCfTtsGateway(MarketItem item) {
        return "cf-tts".equals(item.getCode()) && item.getGatewayOrigin().isEmpty()
                && !cfTtsPilotOrigin.isEmpty();
    }

    public boolean isRequireGatewayForShared() {
        return requireGatewayForShared;
    }

    public void setRequireGatewayForShared(boolean requireGatewayForShared) {
        this.requireGatewayForShared = requireGatewayForShared;
    }

    public Capacity getCapacity() {
        return capacity;
    }

    public void setCapacity(Capacity capacity) {
        this.capacity = capacity == null ? new Capacity() : capacity;
    }

    /**
     * 容量判定配置。
     *
     * <p>口径说明：这里判断的是「算力槽位」而不是「在线人数」。
     * 同一台机器上 30 个人问答和 30 个人生成 PPT 对算力的压力差一个数量级，
     * 用人数当阈值必然误判。槽位取自模型自报的并发上限，是最接近真相的分母。
     */
    public static class Capacity {

        /** 总开关；关闭后 /capacity/v1 返回空列表，前端不显示任何角标。 */
        private boolean enabled = true;

        /** 采集周期（秒），同时也是前端轮询的上限参考。 */
        private int monitorIntervalSeconds = 15;

        /** 占用超过该百分比显示「较忙」。 */
        private int busyPercent = 70;

        /** 占用超过该百分比显示「已满」。 */
        private int fullPercent = 90;

        /**
         * 安全水位（百分比）。模型理论上限 × 该比例 = 对外承诺的可用槽位。
         * 默认 70：留 30% 余量给突发请求，避免顶着上限跑导致所有人一起变慢。
         */
        private int safetyRatioPercent = 70;

        /**
         * 探活超时（毫秒）。检查入口 HTTP 响应，自签证书环境回退到端口探测。
         * 实测现场 nginx 反代在应用挂掉时要 2 秒左右才回 502，2000 太紧会误判，故放宽到 3000。
         */
        private int probeTimeoutMillis = 3000;

        /** 拉取 metrics 的超时（毫秒）。模型忙碌时握手也会变慢，同样放宽到 3000。 */
        private int metricsTimeoutMillis = 3000;

        /** 单次作业平均耗时（秒），仅用于估算「预计等待」。 */
        private int averageJobSeconds = 90;

        /** 真正的算力排队持续多少秒才判定为「已满」，防止瞬时抖动闪红。 */
        private int fullHoldSeconds = 30;

        /** 满载时是否直接拒绝 launch；默认 false（只提示不拦截）。 */
        private boolean enforce = false;

        /** 服务探活失败时是否拒绝 launch；默认 false。 */
        private boolean blockOffline = false;

        /** 参与采集的模型指标源。 */
        private List<ModelMetric> models = new ArrayList<>(Arrays.asList(
                new ModelMetric("Qwen3-Embedding-8B", "http://168.168.9.3:18003/metrics"),
                new ModelMetric("Qwen3-Reranker-8B", "http://168.168.9.3:18004/metrics"),
                new ModelMetric("PaddleOCR-VL-1.6", "http://168.168.9.3:18005/metrics"),
                new ModelMetric("Qwen3-ASR-1.7B", "http://168.168.9.3:18006/metrics"),
                new ModelMetric("Qwen3-TTS-1.7B", "http://168.168.9.3:18007/metrics"),
                new ModelMetric("Qwen-Image-2.1", "http://168.168.9.3:18010/metrics"),
                new ModelMetric("Qwen-Image-Edit-2509", "http://168.168.9.3:18009/metrics")));

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getMonitorIntervalSeconds() {
            return monitorIntervalSeconds;
        }

        public void setMonitorIntervalSeconds(int monitorIntervalSeconds) {
            this.monitorIntervalSeconds = monitorIntervalSeconds;
        }

        public int getBusyPercent() {
            return busyPercent;
        }

        public void setBusyPercent(int busyPercent) {
            this.busyPercent = busyPercent;
        }

        public int getFullPercent() {
            return fullPercent;
        }

        public void setFullPercent(int fullPercent) {
            this.fullPercent = fullPercent;
        }

        public int getSafetyRatioPercent() {
            return safetyRatioPercent;
        }

        public void setSafetyRatioPercent(int safetyRatioPercent) {
            this.safetyRatioPercent = safetyRatioPercent;
        }

        public int getProbeTimeoutMillis() {
            return probeTimeoutMillis;
        }

        public void setProbeTimeoutMillis(int probeTimeoutMillis) {
            this.probeTimeoutMillis = probeTimeoutMillis;
        }

        public int getMetricsTimeoutMillis() {
            return metricsTimeoutMillis;
        }

        public void setMetricsTimeoutMillis(int metricsTimeoutMillis) {
            this.metricsTimeoutMillis = metricsTimeoutMillis;
        }

        public int getAverageJobSeconds() {
            return averageJobSeconds;
        }

        public void setAverageJobSeconds(int averageJobSeconds) {
            this.averageJobSeconds = averageJobSeconds;
        }

        public int getFullHoldSeconds() {
            return fullHoldSeconds;
        }

        public void setFullHoldSeconds(int fullHoldSeconds) {
            this.fullHoldSeconds = fullHoldSeconds;
        }

        public boolean isEnforce() {
            return enforce;
        }

        public void setEnforce(boolean enforce) {
            this.enforce = enforce;
        }

        public boolean isBlockOffline() {
            return blockOffline;
        }

        public void setBlockOffline(boolean blockOffline) {
            this.blockOffline = blockOffline;
        }

        /** 旧目录仍可能引用未提供负载指标的 DeepSeek。仅排除该模型，保留同卡的其他监控项。 */
        public static List<String> monitoredModels(List<String> names) {
            List<String> result = names == null ? new ArrayList<>() : new ArrayList<>(names);
            result.removeIf("DeepSeekV41-Flash"::equals);
            return result;
        }

        public List<ModelMetric> getModels() {
            return models;
        }

        public void setModels(List<ModelMetric> models) {
            this.models = models == null ? new ArrayList<ModelMetric>() : models;
        }
    }

    /** 一个模型的指标地址及可选的独立健康检查。 */
    public static class ModelMetric {

        /** 必须与卡片 capacity-models 里引用的名字一致。 */
        private String name;

        /** 模型服务实际提供的指标地址。 */
        private String metricsUrl;

        /** 指标缺失时确认服务连通性，只用于说明，不能代替并发样本。 */
        private String healthUrl;

        public ModelMetric() {
        }

        private ModelMetric(String name, String metricsUrl) {
            this(name, metricsUrl, null);
        }

        private ModelMetric(String name, String metricsUrl, String healthUrl) {
            this.name = name;
            this.metricsUrl = metricsUrl;
            this.healthUrl = healthUrl;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getMetricsUrl() {
            return metricsUrl;
        }

        public void setMetricsUrl(String metricsUrl) {
            this.metricsUrl = metricsUrl;
        }

        public String getHealthUrl() {
            return healthUrl;
        }

        public void setHealthUrl(String healthUrl) {
            this.healthUrl = healthUrl;
        }
    }

    /**
     * 单个智能体配置。
     */
    public static class MarketItem {

        /** 唯一编码，前端点击时回传。 */
        private String code;

        private String name;

        private String category;

        private String description;

        private String icon;

        /** none=直接打开；oidc=走免密票据（关闭免密时退回普通登录）。 */
        private String authType = "none";

        /** 是否上架，默认上架。 */
        private boolean enabled = true;

        /** 该应用是否走免密；默认关闭，发布时逐个打开。 */
        private boolean ssoEnabled = false;

        /** IdP 侧的 client_id，例如 presenton-cps。 */
        private String clientId;

        /** 直接打开的地址（authType=none 时使用）。 */
        private String entryUrl;
        private String gatewayOrigin = "";

        public String getGatewayOrigin() {
            return gatewayOrigin;
        }

        public void setGatewayOrigin(String gatewayOrigin) {
            this.gatewayOrigin = gatewayOrigin == null ? "" : gatewayOrigin.trim();
        }

        /** 关闭免密时的普通登录地址（authType=oidc 且未开免密时使用，留空则用 entryUrl）。 */
        private String fallbackUrl;

        /** 免密链路起点：应用自己的登录入口，必须与 IdP 的 sso.clients[*].sso_login_url 一致。 */
        private String ssoLoginUrl;

        /**
         * 该卡消耗哪些模型的算力；引用 capacity.models 里的 name。
         * 留空表示只做存活探测、不判断忙闲（适合没有算力瓶颈的纯静态工具）。
         */
        private List<String> capacityModels = new ArrayList<>();

        /** 探活地址，默认取 entryUrl；同一张卡入口和真实服务不同端口时可以单独指定。 */
        private String probeUrl;

        /**
         * 手工指定槽位上限，大于 0 时优先于自动计算。
         * 适合瓶颈在应用自身而不是模型的卡，例如视频摘要只允许 1 个并发生成。
         */
        private int capacitySlots = 0;

        private boolean monitorEnabled = true;
        private boolean noticeEnabled = true;

        public boolean isMonitorEnabled() { return monitorEnabled; }
        public void setMonitorEnabled(boolean monitorEnabled) { this.monitorEnabled = monitorEnabled; }
        public boolean isNoticeEnabled() { return noticeEnabled; }
        public void setNoticeEnabled(boolean noticeEnabled) { this.noticeEnabled = noticeEnabled; }

        private Integer sortNo;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public String getIcon() {
            return icon;
        }

        public void setIcon(String icon) {
            this.icon = icon;
        }

        public String getAuthType() {
            return authType;
        }

        public void setAuthType(String authType) {
            this.authType = authType;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isSsoEnabled() {
            return ssoEnabled;
        }

        public void setSsoEnabled(boolean ssoEnabled) {
            this.ssoEnabled = ssoEnabled;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getEntryUrl() {
            return entryUrl;
        }

        public void setEntryUrl(String entryUrl) {
            this.entryUrl = entryUrl;
        }

        public String getFallbackUrl() {
            return fallbackUrl;
        }

        public void setFallbackUrl(String fallbackUrl) {
            this.fallbackUrl = fallbackUrl;
        }

        public String getSsoLoginUrl() {
            return ssoLoginUrl;
        }

        public void setSsoLoginUrl(String ssoLoginUrl) {
            this.ssoLoginUrl = ssoLoginUrl;
        }

        public Integer getSortNo() {
            return sortNo;
        }

        public void setSortNo(Integer sortNo) {
            this.sortNo = sortNo;
        }

        public List<String> getCapacityModels() {
            return capacityModels;
        }

        public void setCapacityModels(List<String> capacityModels) {
            this.capacityModels = Capacity.monitoredModels(capacityModels);
        }

        public String getProbeUrl() {
            return probeUrl;
        }

        public void setProbeUrl(String probeUrl) {
            this.probeUrl = probeUrl;
        }

        public int getCapacitySlots() {
            return capacitySlots;
        }

        public void setCapacitySlots(int capacitySlots) {
            this.capacitySlots = capacitySlots;
        }
    }
}
