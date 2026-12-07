package avicit.form.agentmarket.supermarket.service;

import avicit.form.agentmarket.supermarket.config.AgentMarketProperties;
import avicit.form.agentmarket.supermarket.dto.AgentCapacityDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.net.ssl.SSLException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 智能体运行状态采集：告诉用户「现在能不能用」，而不是让他对着转圈猜。
 *
 * <p>判定口径是「算力槽位」不是「在线人数」。同一台机器上 30 个人问答和 30 个人生成 PPT
 * 对算力压力差一个数量级，人数阈值必然误判。应用优先使用配置的槽位上限，
 * 否则按模型自报的 {@code kv_cache_max_concurrency}、引擎数和安全水位计算。
 *
 * <p>三条硬规则：
 * <ol>
 *   <li>接口只读内存快照，绝不现场探测——采集慢不能让用户等。</li>
 *   <li>采集失败不抛异常，降级成 {@code unknown} 并标记 stale，宁可说「未知」也不谎报「可用」。</li>
 *   <li>达到占用阈值或持续排队时显示「已满」，启动是否拦截由平台配置决定。</li>
 * </ol>
 *
 * @author cps5-dev
 */
@Service
public class AgentCapacityService {

    private static final Logger logger = LoggerFactory.getLogger(AgentCapacityService.class);

    // Prometheus 样本可以带标签和可选时间戳，第三组始终是样本值。
    private static final Pattern METRIC_LINE = Pattern.compile(
            "^([a-zA-Z_:][a-zA-Z0-9_:]*)(?:\\{(.*)\\})?[ \\t]+(\\S+)(?:[ \\t]+\\S+)?[ \\t]*$");
    private static final Pattern ENGINE_TAG = Pattern.compile("(?:^|,)\\s*(?:engine|replica)=\"([^\"]+)\"");
    private static final Pattern REASON_TAG = Pattern.compile("(?:^|,)\\s*reason=\"([^\"]+)\"");
    private static final Pattern MAX_CONCURRENCY_TAG = Pattern.compile(
            "(?:^|,)\\s*kv_cache_max_concurrency=\"([0-9.]+)\"");

    private final AgentMarketProperties properties;

    private final AgentMarketCatalog catalog;

    public AgentCapacityService(
        AgentMarketProperties properties,
        AgentMarketCatalog catalog) {
        this.properties = properties;
        this.catalog = catalog;
    }

    /** code -> 快照；只由采集线程写，接口线程读。 */
    private final Map<String, AgentCapacityDto> snapshot = new ConcurrentHashMap<>();

    /** 模型名 -> 最近一次采样。 */
    private final Map<String, ModelSample> samples = new ConcurrentHashMap<>();

    /** 应用编码对应的排队开始时间，用来过滤瞬时抖动。 */
    private final Map<String, Long> waitingSince = new ConcurrentHashMap<>();

    private ScheduledExecutorService scheduler;
    private ExecutorService workers;

    private volatile long lastCollectedAt = 0L;

    /** 单次模型指标采样结果。 */
    private static class ModelSample {
        double running;
        double waitingCapacity;
        double kvPercent;
        double maxConcurrency;
        int engines;
        boolean ok;
        boolean healthResponded;

        double theoreticalSlots() {
            return maxConcurrency > 0 && engines > 0 ? maxConcurrency * engines : 0;
        }
    }

    /** 对外展示探测方式，TCP 连接耗时不能当成应用的 HTTP 响应。 */
    private static class ProbeResult {
        private final String method;
        private final long latencyMs;

        ProbeResult(String method, long started) {
            this.method = method;
            this.latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        }
    }

    @PostConstruct
    public void start() {
        if (properties.getCapacity() == null || !properties.getCapacity().isEnabled()) {
            logger.info("智能体容量监控未开启（cps.agent-market-runtime.capacity.enabled=false）");
            return;
        }
        int interval = properties.getCapacity().getMonitorIntervalSeconds();
        scheduler = Executors.newSingleThreadScheduledExecutor(named("agent-capacity-collector"));
        workers = Executors.newFixedThreadPool(6, named("agent-capacity-probe"));
        scheduler.scheduleWithFixedDelay(this::refreshQuietly, 3, interval, TimeUnit.SECONDS);
        logger.info("智能体容量监控已启动：采集周期 {}s", interval);
    }

    @PreDestroy
    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        if (workers != null) {
            workers.shutdownNow();
        }
    }

    /**
     * 目录状态：顺序与配置一致，未采集到数据的卡片补一条 unknown，前端不必判空。
     */
    public List<AgentCapacityDto> list() {
        List<AgentCapacityDto> result = new ArrayList<>();
        if (properties.getCapacity() == null || !properties.getCapacity().isEnabled()) {
            return result;
        }
        long now = System.currentTimeMillis() / 1000L;
        for (AgentMarketProperties.MarketItem item : catalog.listPublished()) {
            if (!item.isEnabled() || !item.isMonitorEnabled()) {
                continue;
            }
            AgentCapacityDto dto = get(item.getCode());
            if (dto == null) {
                dto = new AgentCapacityDto();
                dto.setCode(item.getCode());
                dto.setState(AgentCapacityDto.STATE_UNKNOWN);
                dto.setReason("运行状态采集尚未完成");
                dto.setUpdatedAt(now);
                dto.setStale(true);
            }
            result.add(dto);
        }
        return result;
    }

    /** 目录展示和启动校验共用同样的快照过期规则。 */
    public AgentCapacityDto get(String code) {
        AgentMarketProperties.Capacity cfg = properties.getCapacity();
        if (code == null || cfg == null || !cfg.isEnabled()) {
            return null;
        }
        AgentCapacityDto dto = snapshot.get(code);
        long staleAfter = Math.max(60L, cfg.getMonitorIntervalSeconds() * 3L);
        long now = System.currentTimeMillis() / 1000L;
        return dto != null && now - dto.getUpdatedAt() > staleAfter ? expired(dto) : dto;
    }

    /** 过期数据只显示状态未知，避免旧排队数误导用户或阻止启动。 */
    private AgentCapacityDto expired(AgentCapacityDto src) {
        AgentCapacityDto dto = new AgentCapacityDto();
        dto.setCode(src.getCode());
        dto.setStale(true);
        dto.setUpdatedAt(src.getUpdatedAt());
        dto.setReason("状态已过期，可尝试进入");
        return dto;
    }

    /** 采集一次；供定时任务和自测脚本调用。 */
    public void refreshQuietly() {
        try {
            doRefresh();
        } catch (RuntimeException e) {
            logger.warn("智能体容量采集异常，本轮保持上一次结果：{}", e.toString());
        }
    }

    private void doRefresh() {
        AgentMarketProperties.Capacity cfg = properties.getCapacity();
        long now = System.currentTimeMillis() / 1000L;

        List<AgentMarketProperties.MarketItem> targets = new ArrayList<>();
        Set<String> activeCodes = new HashSet<>();
        Set<String> requiredModels = new HashSet<>();
        for (AgentMarketProperties.MarketItem item : catalog.listPublished()) {
            if (item.isEnabled() && item.isMonitorEnabled()) {
                targets.add(item);
                activeCodes.add(item.getCode());
                requiredModels.addAll(item.getCapacityModels());
            }
        }
        snapshot.keySet().retainAll(activeCodes);
        waitingSince.keySet().retainAll(activeCodes);

        Map<String, ModelSample> fresh = new HashMap<>();
        for (AgentMarketProperties.ModelMetric metric : cfg.getModels()) {
            if (requiredModels.contains(metric.getName())) {
                ModelSample sample = fetchModel(metric);
                if (!sample.ok && metric.getHealthUrl() != null) {
                    ProbeResult health = probe(metric.getHealthUrl(), cfg.getProbeTimeoutMillis());
                    sample.healthResponded = health != null && "http".equals(health.method);
                }
                fresh.put(metric.getName(), sample);
            }
        }
        samples.keySet().retainAll(fresh.keySet());
        samples.putAll(fresh);

        List<Future<AgentCapacityDto>> futures = new ArrayList<>();
        for (final AgentMarketProperties.MarketItem item : targets) {
            futures.add(workers.submit(new Callable<AgentCapacityDto>() {
                @Override
                public AgentCapacityDto call() {
                    return compute(item, now);
                }
            }));
        }
        for (Future<AgentCapacityDto> future : futures) {
            try {
                AgentCapacityDto dto = future.get(8, TimeUnit.SECONDS);
                if (dto != null) {
                    snapshot.put(dto.getCode(), dto);
                }
            } catch (Exception e) {
                logger.warn("单卡状态计算超时或失败：{}", e.toString());
            }
        }
        lastCollectedAt = now;
    }

    /**
     * 一张卡的状态：先看服务活不活，再看算力紧不紧。
     */
    private AgentCapacityDto compute(AgentMarketProperties.MarketItem item, long now) {
        AgentMarketProperties.Capacity cfg = properties.getCapacity();
        AgentCapacityDto dto = new AgentCapacityDto();
        dto.setCode(item.getCode());
        dto.setUpdatedAt(now);

        // 探活目标是「用户实际会访问的入口」：
        // 配了网关就以网关为准——网关在跑、后端旧端口收口了，也不能判成离线。
        String gatewayOrigin = properties.gatewayOrigin(item);
        String probeTarget = firstNonBlank(gatewayOrigin, item.getProbeUrl());
        if (probeTarget == null || probeTarget.isEmpty()) {
            waitingSince.remove(item.getCode());
            dto.setState(AgentCapacityDto.STATE_UNKNOWN);
            dto.setReason("未配置运行监控");
            return dto;
        }
        ProbeResult check = probe(probeTarget, cfg.getProbeTimeoutMillis());
        if (check == null) {
            waitingSince.remove(item.getCode());
            dto.setState(AgentCapacityDto.STATE_OFFLINE);
            dto.setReason("服务未响应，请联系管理员");
            return finish(dto);
        }
        dto.setReachable(true);
        dto.setProbeMethod(check.method);
        dto.setProbeLatencyMs(check.latencyMs);
        String probeDetail = ("http".equals(check.method) ? "入口响应 " : "端口连通 ") + check.latencyMs + " 毫秒";

        if (item.getCapacityModels().isEmpty()) {
            waitingSince.remove(item.getCode());
            // 没有算力口径的卡（纯静态工具）：只保证「活着就可用」，不编造百分比。
            dto.setState(AgentCapacityDto.STATE_OK);
            dto.setMetricsStatus(AgentCapacityDto.METRICS_NOT_CONFIGURED);
            dto.setReason(probeDetail + "，当前只监测入口");
            return finish(dto);
        }

        double used = 0;
        double waiting = 0;
        double theoretical = 0;
        boolean completeCapacity = true;
        Set<String> modelNames = new LinkedHashSet<>(item.getCapacityModels());
        List<String> missingModels = new ArrayList<>();
        for (String modelName : modelNames) {
            ModelSample sample = samples.get(modelName);
            if (sample == null || !sample.ok) {
                missingModels.add(sample != null && sample.healthResponded ? modelName + " 服务可达" : modelName);
                continue;
            }
            used += sample.running;
            waiting += sample.waitingCapacity;
            double slots = sample.theoreticalSlots();
            completeCapacity &= slots > 0;
            theoretical += slots;
        }

        // 应用入口通过探活时继续显示可用。缺少模型样本只说明无法计算完整并发负载。
        String coverage = "";
        if (missingModels.size() == modelNames.size()) {
            waitingSince.remove(item.getCode());
            dto.setState(AgentCapacityDto.STATE_OK);
            dto.setReason(probeDetail + "，模型负载暂不可读（" + String.join("、", missingModels) + "）");
            return finish(dto);
        }
        if (missingModels.isEmpty()) {
            dto.setMetricsStatus(AgentCapacityDto.METRICS_AVAILABLE);
        } else {
            dto.setMetricsStatus(AgentCapacityDto.METRICS_PARTIAL);
            coverage = "，部分模型负载暂不可读（" + String.join("、", missingModels) + "）";
        }

        int capacity = 0;
        if (missingModels.isEmpty()) {
            if (item.getCapacitySlots() > 0) {
                capacity = item.getCapacitySlots();
            } else if (completeCapacity && theoretical > 0) {
                capacity = (int) Math.max(1, Math.round(theoretical * cfg.getSafetyRatioPercent() / 100.0));
            }
        }

        int usedInt = (int) Math.round(used);
        int waitingInt = (int) Math.round(waiting);
        dto.setUsed(usedInt);
        dto.setWaiting(waitingInt);
        dto.setCapacity(capacity);
        dto.setPercent(capacity <= 0 ? -1 : Math.min(100, (int) Math.round(usedInt * 100.0 / capacity)));

        // 仅部分模型有数据时可以提示已观测到的排队，无法用来判定整张卡已满。
        boolean sustainedWait = isSustainedWaiting(item.getCode(), missingModels.isEmpty() ? waitingInt : 0,
                now, cfg.getFullHoldSeconds());
        String state;
        if (sustainedWait || dto.getPercent() >= cfg.getFullPercent()) {
            state = AgentCapacityDto.STATE_FULL;
        } else if (dto.getPercent() >= cfg.getBusyPercent() || waitingInt > 0) {
            state = AgentCapacityDto.STATE_BUSY;
        } else {
            state = AgentCapacityDto.STATE_OK;
        }
        dto.setState(state);

        int eta = 0;
        if (waitingInt > 0 && capacity > 0 && cfg.getAverageJobSeconds() > 0) {
            eta = (int) Math.max(5, Math.round(waitingInt * (double) cfg.getAverageJobSeconds() / capacity));
        }
        dto.setEtaSeconds(eta);
        dto.setReason(probeDetail + "，" + reasonOf(state, dto, eta) + coverage);
        return finish(dto);
    }

    /**
     * 收尾：把「能不能进」的最终判定写进 DTO。
     *
     * <p>由后端配置（enforce / block-offline）唯一决定，前端只看 {@code blocked} 字段。
     * 之前前端自己拿 state === offline 硬拦，和 {@code block-offline: false} 自相矛盾，
     * 一旦探活目标配错就会把正常应用挡在门外。
     */
    private AgentCapacityDto finish(AgentCapacityDto dto) {
        AgentMarketProperties.Capacity cfg = properties.getCapacity();
        boolean blocked = (cfg.isBlockOffline() && AgentCapacityDto.STATE_OFFLINE.equals(dto.getState()))
                || (cfg.isEnforce() && AgentCapacityDto.STATE_FULL.equals(dto.getState()));
        dto.setBlocked(blocked);
        return dto;
    }

    private String reasonOf(String state, AgentCapacityDto dto, int eta) {
        String usage = dto.getCapacity() > 0 ? "（" + dto.getUsed() + "/" + dto.getCapacity() + "）" : "";
        if (dto.getWaiting() > 0) {
            return "当前有 " + dto.getWaiting() + " 个模型请求在等待调度" + usage
                    + (eta > 0 ? "，响应可能慢约 " + humanDuration(eta) : "，响应可能较慢");
        }
        if (AgentCapacityDto.STATE_FULL.equals(state)) {
            return "并发占用已达提示上限" + usage + "，响应可能较慢";
        }
        if (AgentCapacityDto.STATE_BUSY.equals(state)) {
            return "当前较忙" + usage + "，响应可能较慢";
        }
        return "可用";
    }

    /** 只有「真排队」持续够久才算满，避免一个长请求把状态打成红色。 */
    private boolean isSustainedWaiting(String code, int waiting, long now, int holdSeconds) {
        if (waiting <= 0) {
            waitingSince.remove(code);
            return false;
        }
        Long since = waitingSince.get(code);
        if (since == null) {
            waitingSince.put(code, now);
            return holdSeconds <= 0;
        }
        return now - since >= holdSeconds;
    }

    private static String humanDuration(int seconds) {
        if (seconds < 60) {
            return seconds + " 秒";
        }
        int minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + " 分钟";
        }
        return (minutes / 60) + " 小时";
    }

    private ModelSample fetchModel(AgentMarketProperties.ModelMetric metric) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(metric.getMetricsUrl());
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(properties.getCapacity().getMetricsTimeoutMillis());
            conn.setReadTimeout(properties.getCapacity().getMetricsTimeoutMillis());
            conn.setRequestProperty("User-Agent", "cps-agent-market");
            conn.setInstanceFollowRedirects(false);
            int code = conn.getResponseCode();
            if (code != 200) {
                logger.debug("模型指标返回 {}：{}", code, metric.getMetricsUrl());
                return new ModelSample();
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                ModelSample sample = readModel(reader);
                if (!sample.ok) {
                    logger.warn("模型指标缺少有效的运行请求数，运行状态置为未知：{}", metric.getName());
                }
                return sample;
            }
        } catch (Exception e) {
            logger.debug("模型指标采集失败 {}：{}", metric.getName(), e.toString());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return new ModelSample();
    }

    private ModelSample readModel(BufferedReader reader) throws IOException {
        ModelSample sample = new ModelSample();
        Set<String> engines = new HashSet<>();
        double omniRunning = 0;
        double omniWaiting = 0;
        double totalWaiting = 0;
        double capacityWaiting = 0;
        boolean hasOmniRunning = false;
        boolean hasOmniWaiting = false;
        boolean hasWaitingReasons = false;
        String line;
        int budget = 4 * 1024 * 1024;
        while ((line = reader.readLine()) != null) {
            budget -= line.length() + 1;
            if (budget < 0) {
                // 截断的响应可能缺少后半段的汇总样本，不能用于判定忙闲。
                return new ModelSample();
            }
            if (!line.startsWith("vllm:") && !line.startsWith("vllm_omni:")) {
                continue;
            }
            Matcher row = METRIC_LINE.matcher(line);
            if (!row.matches()) {
                continue;
            }
            double count = parseDouble(row.group(3));
            if (!Double.isFinite(count) || count < 0) {
                continue;
            }
            String labels = row.group(2);
            switch (row.group(1)) {
                case "vllm_omni:num_requests_running":
                    omniRunning += count;
                    hasOmniRunning = true;
                    break;
                case "vllm:num_requests_running":
                    String engine = tag(labels, ENGINE_TAG);
                    engines.add(engine == null ? "" : engine);
                    sample.running += count;
                    sample.ok = true;
                    break;
                case "vllm_omni:num_requests_waiting":
                    omniWaiting += count;
                    hasOmniWaiting = true;
                    break;
                case "vllm:num_requests_waiting_by_reason":
                    String reason = tag(labels, REASON_TAG);
                    if (reason != null) {
                        hasWaitingReasons = true;
                        if ("capacity".equals(reason)) {
                            capacityWaiting += count;
                        }
                    }
                    break;
                case "vllm:num_requests_waiting":
                    totalWaiting += count;
                    break;
                case "vllm:kv_cache_usage_perc":
                case "vllm:gpu_cache_usage_perc":
                    sample.kvPercent = Math.max(sample.kvPercent, count);
                    break;
                case "vllm:cache_config_info":
                    String raw = tag(labels, MAX_CONCURRENCY_TAG);
                    if (raw != null) {
                        sample.maxConcurrency = Math.max(sample.maxConcurrency, parseDouble(raw));
                    }
                    break;
                default:
                    break;
            }
        }
        // Omni 汇总和阶段明细描述同一批请求。汇总存在时按整条流水线计数，包括真实的零值。
        if (hasOmniRunning) {
            sample.running = omniRunning;
            sample.ok = true;
        }
        if (hasOmniWaiting) {
            sample.waitingCapacity = omniWaiting;
        } else {
            sample.waitingCapacity = hasWaitingReasons ? capacityWaiting : totalWaiting;
        }
        sample.engines = Math.max(1, engines.size());
        return sample;
    }

    private static String tag(String line, Pattern pattern) {
        if (line == null) {
            return null;
        }
        Matcher m = pattern.matcher(line);
        return m.find() ? m.group(1) : null;
    }

    private static double parseDouble(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private ProbeResult probe(String target, int timeoutMillis) {
        if (target == null || target.trim().isEmpty()) {
            return null;
        }
        URI uri;
        try {
            uri = URI.create(target.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
        String host = uri.getHost();
        if (host == null) {
            return null;
        }
        long started = System.nanoTime();
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) uri.toURL().openConnection();
            conn.setConnectTimeout(timeoutMillis);
            conn.setReadTimeout(timeoutMillis);
            conn.setInstanceFollowRedirects(false);
            int status = conn.getResponseCode();
            // 需要登录和跳转到登录页都说明入口在响应。反代返回 5xx 属于探活失败。
            boolean responding = (status >= 200 && status < 400) || status == 401 || status == 403 || status == 405;
            return responding ? new ProbeResult("http", started) : null;
        } catch (SSLException e) {
            // 自签证书环境保留原有端口探测，沿用 JVM 的正常证书校验。
            int port = uri.getPort() > 0 ? uri.getPort() : 443;
            try (Socket socket = new Socket()) {
                long connecting = System.nanoTime();
                socket.connect(new InetSocketAddress(host, port), timeoutMillis);
                return new ProbeResult("tcp", connecting);
            } catch (Exception ignored) {
                return null;
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }

    private static ThreadFactory named(final String prefix) {
        final AtomicInteger seq = new AtomicInteger(1);
        return new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, prefix + "-" + seq.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
        };
    }

    /** 供运维页/自测使用的只读统计，不放内部对象避免序列化问题。 */
    public Map<String, Object> diagnostics() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("enabled", properties.getCapacity() != null && properties.getCapacity().isEnabled());
        info.put("lastCollectedAt", lastCollectedAt);
        info.put("cards", snapshot.size());
        int healthy = 0;
        for (ModelSample sample : samples.values()) {
            if (sample.ok) {
                healthy++;
            }
        }
        info.put("modelSources", samples.size());
        info.put("modelSourcesOnline", healthy);
        return info;
    }
}
