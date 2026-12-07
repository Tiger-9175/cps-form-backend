package avicit.form.agentmarket.supermarket.dto;

/**
 * 智能体运行状态（前端用来决定角标、提示与是否允许进入）。
 *
 * <p>设计原则：宁可显示「状态未知」，也不要谎报「可用」。用户点进去卡住 30 秒，
 * 比提前告诉他「现在忙，预计 3 分钟」糟糕得多。
 *
 * @author cps5-dev
 */
public class AgentCapacityDto {

    /** 正常可用。 */
    public static final String STATE_OK = "ok";
    /** 可用但算力吃紧，进入后等待会明显变长。 */
    public static final String STATE_BUSY = "busy";
    /** 并发占用达到阈值或模型持续排队。 */
    public static final String STATE_FULL = "full";
    /** 服务探活失败，进去也是打不开。 */
    public static final String STATE_OFFLINE = "offline";
    /** 暂无可用的入口探活结果。 */
    public static final String STATE_UNKNOWN = "unknown";

    public static final String METRICS_AVAILABLE = "available";
    public static final String METRICS_PARTIAL = "partial";
    public static final String METRICS_UNAVAILABLE = "unavailable";
    public static final String METRICS_NOT_CONFIGURED = "not_configured";

    private String code;

    /** ok / busy / full / offline / unknown。 */
    private String state = STATE_UNKNOWN;

    /** 当前占用槽位。 */
    private int used;

    /** 槽位上限；0 表示没有可用容量口径。 */
    private int capacity;

    /** 占用百分比，0~100；capacity 为 0 时给 -1。 */
    private int percent = -1;

    /** 模型当前等待调度的请求数。 */
    private int waiting;

    /** 面向用户的一句话原因，前端直接展示。 */
    private String reason;

    /** 按当前模型队列粗估的等待秒数，0 表示没有可支撑的估计。 */
    private int etaSeconds;

    /** 服务探活是否通过。 */
    private boolean reachable;

    /** 模型指标覆盖情况，独立于应用入口状态。 */
    private String metricsStatus = METRICS_UNAVAILABLE;

    /** 本轮入口探测的方式，HTTP 响应与 TCP 连通分开记录。 */
    private String probeMethod;

    /** HTTP 响应或 TCP 建连耗时，毫秒。缺少测量时为 null。 */
    private Long probeLatencyMs;

    /** 数据是否为上一次采集的旧值（采集失败时置 true）。 */
    private boolean stale;

    /**
     * 是否禁止进入。
     *
     * <p>由后端按 {@code enforce} / {@code block-offline} 两个开关统一判定，
     * 前端只看这个字段，不要自己拿 state 猜——否则会出现「后端允许、前端拦下」的矛盾。
     * 默认 false：能进就让人进，宁可慢也不劝退。
     */
    private boolean blocked;

    /** 采集时间（epoch 秒）。 */
    private long updatedAt;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public int getUsed() {
        return used;
    }

    public void setUsed(int used) {
        this.used = used;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getPercent() {
        return percent;
    }

    public void setPercent(int percent) {
        this.percent = percent;
    }

    public int getWaiting() {
        return waiting;
    }

    public void setWaiting(int waiting) {
        this.waiting = waiting;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public int getEtaSeconds() {
        return etaSeconds;
    }

    public void setEtaSeconds(int etaSeconds) {
        this.etaSeconds = etaSeconds;
    }

    public boolean isReachable() {
        return reachable;
    }

    public void setReachable(boolean reachable) {
        this.reachable = reachable;
    }

    public String getMetricsStatus() {
        return metricsStatus;
    }

    public void setMetricsStatus(String metricsStatus) {
        this.metricsStatus = metricsStatus;
    }

    public String getProbeMethod() {
        return probeMethod;
    }

    public void setProbeMethod(String probeMethod) {
        this.probeMethod = probeMethod;
    }

    public Long getProbeLatencyMs() {
        return probeLatencyMs;
    }

    public void setProbeLatencyMs(Long probeLatencyMs) {
        this.probeLatencyMs = probeLatencyMs;
    }

    public boolean isStale() {
        return stale;
    }

    public void setStale(boolean stale) {
        this.stale = stale;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }
}
