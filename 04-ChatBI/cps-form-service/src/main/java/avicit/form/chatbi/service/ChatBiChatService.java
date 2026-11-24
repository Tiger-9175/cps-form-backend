package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiCancelledException;
import avicit.form.chatbi.common.ChatBiLlmContext;
import avicit.form.chatbi.common.ChatBiPermissionContext;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiProperties;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.dto.ChatTurn;
import avicit.form.chatbi.entity.ChatBiConversation;
import avicit.form.chatbi.entity.ChatBiMessage;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 问数编排：语义路由 → 指标平台 API → 图表推荐 → 结果组装。
 *
 * <p>平台不直连业务数据库：只有 SOURCE=API 的指标可命中并调用指标平台取权威口径；
 * 未命中时不生成/执行 SQL，只返回相似指标候选。</p>
 *
 * <p>多轮：按 sessionId 缓存最近若干轮与指标 API 原始数据，支持在已返回结果上追问分析；
 * 单值结果按上月再查一次做同环比。</p>
 */
@Service
public class ChatBiChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiChatService.class);

    /** 路由一次多取的候选数 */
    private static final int CANDIDATE_SCAN = 20;
    /** 展示给用户的候选个数上限 */
    private static final int MAX_CANDIDATES = 5;

    public interface StepListener {
        default void onStep(String stage, String message) {
        }

        default void onSql(String sql, String thought, int attempt) {
        }
    }

    private final ChatBiSemanticCacheService cache;
    private final ChatBiChartAdvisor chartAdvisor;
    private final ChatBiSemanticRouter semanticRouter;
    private final ChatBiMetricRecallService metricRecallService;
    private final ChatBiApiExecutor apiExecutor;
    private final ChatBiSqlExecutor sqlExecutor;
    private final ChatBiAuditService auditService;
    private final ChatBiResultAnalyzer resultAnalyzer;
    private final ChatBiLlmRouter llmRouter;
    private final ChatBiTableAnalyzer tableAnalyzer;
    private final ChatBiConversationService conversationService;
    private final ChatBiAlertService alertService;
    private final ChatBiRouteLogService routeLogService;
    private final ChatBiDialogueStateService dialogueStateService;
    private final ChatBiDialoguePlanService dialoguePlanService;
    private final ChatBiPlanCompiler planCompiler;
    private final ChatBiTrustService trustService;
    private final ChatBiProperties props;

    /** 会话历史：sessionId → 最近几轮（队首最新）；按访问序 LRU 淘汰。 */
    private final Map<String, Deque<ChatTurn>> sessions = Collections.synchronizedMap(
            new LinkedHashMap<String, Deque<ChatTurn>>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Deque<ChatTurn>> eldest) {
                    return size() > props.getSession().getMaxSessions();
                }
            });

    /** 会话内指标数据：sessionId → (指标编码 → 最近一次返回)，独立于轮次历史。 */
    private final Map<String, LinkedHashMap<String, ChatTurn>> sessionApiData = Collections.synchronizedMap(
            new LinkedHashMap<String, LinkedHashMap<String, ChatTurn>>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, LinkedHashMap<String, ChatTurn>> eldest) {
                    return size() > props.getSession().getMaxSessions();
                }
            });

    /** 用户主动停止：问数过程中在关键节点检查，命中后中断并落一条“已停止生成”失败消息。 */
    private final Set<String> cancelled = ConcurrentHashMap.newKeySet();

    /** 会话内派生表序号，避免连续宽表分析互相覆盖。 */
    private final AtomicLong tableSeq = new AtomicLong();

    /** 指标 API 短 TTL 缓存：相同指标+问题 60 秒内复用；接口失败时回退最近一次结果。 */
    private static final long METRIC_CACHE_TTL_MS = 60000L;
    private final Map<String, CachedApiOutcome> metricCache = Collections.synchronizedMap(
            new LinkedHashMap<String, CachedApiOutcome>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, CachedApiOutcome> eldest) {
                    return size() > 200;
                }
            });

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static class CachedApiOutcome {
        private final ChatBiApiExecutor.ApiOutcome outcome;
        private final long time;

        private CachedApiOutcome(ChatBiApiExecutor.ApiOutcome outcome, long time) {
            this.outcome = outcome;
            this.time = time;
        }
    }

    public ChatBiChatService(ChatBiSemanticCacheService cache,
                             ChatBiChartAdvisor chartAdvisor,
                             ChatBiSemanticRouter semanticRouter,
                             ChatBiMetricRecallService metricRecallService,
                             ChatBiApiExecutor apiExecutor,
                             ChatBiSqlExecutor sqlExecutor,
                             ChatBiAuditService auditService,
                             ChatBiResultAnalyzer resultAnalyzer,
                             ChatBiLlmRouter llmRouter,
                             ChatBiTableAnalyzer tableAnalyzer,
                             ChatBiConversationService conversationService,
                             ChatBiAlertService alertService,
                             ChatBiRouteLogService routeLogService,
                             ChatBiDialogueStateService dialogueStateService,
                             ChatBiDialoguePlanService dialoguePlanService,
                             ChatBiPlanCompiler planCompiler,
                             ChatBiTrustService trustService,
                             ChatBiProperties props) {
        this.cache = cache;
        this.chartAdvisor = chartAdvisor;
        this.semanticRouter = semanticRouter;
        this.metricRecallService = metricRecallService;
        this.apiExecutor = apiExecutor;
        this.sqlExecutor = sqlExecutor;
        this.auditService = auditService;
        this.resultAnalyzer = resultAnalyzer;
        this.llmRouter = llmRouter;
        this.tableAnalyzer = tableAnalyzer;
        this.conversationService = conversationService;
        this.alertService = alertService;
        this.routeLogService = routeLogService;
        this.dialogueStateService = dialogueStateService;
        this.dialoguePlanService = dialoguePlanService;
        this.planCompiler = planCompiler;
        this.trustService = trustService;
        this.props = props;
    }

    public ChatBiAskResult ask(String question, String sessionId, ChatBiUser user, StepListener listener) {
        return ask(question, sessionId, user, listener, true);
    }

    /**
     * @param appendUser 是否把问题作为新的用户消息落库；重新生成时为 false（保留原用户问题）
     */
    public ChatBiAskResult ask(String question, String sessionId, ChatBiUser user,
                               StepListener listener, boolean appendUser) {
        long start = System.currentTimeMillis();
        // 服务端会话：确保会话存在并记录用户问题（会话ID即前端 sessionId）
        ChatBiConversation conversation = conversationService.ensure(sessionId, user);
        String conversationId = conversation.getId();
        Long userMessageId = null;
        if (appendUser) {
            userMessageId = conversationService.appendUser(conversationId, question);
        }

        // 上一次空闲时点的“停止”不应影响本次提问：每次 ask 开始时清理陈旧标记
        cancelled.remove(conversationId);
        // 供 LLM 用量统计归属到当前用户/会话
        ChatBiLlmContext.set(conversationId, user == null ? null : user.getUserId());
        ChatBiPermissionContext.set(user);

        ChatBiAskResult result;
        try {
            checkCancelled(conversationId);
            result = doAsk(question, conversationId, listener);
        } catch (Exception e) {
            result = new ChatBiAskResult();
            result.setQuestion(question);
            result.setSuccess(false);
            result.setError(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            result.setMode("指标API");
            result.setElapsedMs(System.currentTimeMillis() - start);
            result.setConversationId(conversationId);
            result.setUserMessageId(userMessageId);
            conversationService.appendAssistant(conversationId, result);
            auditService.log(question, conversationId, result, user);
            throw e;
        } finally {
            cancelled.remove(conversationId);
            ChatBiPermissionContext.clear();
            ChatBiLlmContext.clear();
        }
        result.setConversationId(conversationId);
        result.setUserMessageId(userMessageId);
        if (result.isSuccess()) {
            result.setAnomalyNote(detectAnomalies(result.getColumns(), result.getRows()));
            if (result.getMetricCode() != null && !result.getMetricCode().trim().isEmpty()) {
                result.setAlertMessages(alertService.evaluate(user.getUserId(), result.getMetricCode(),
                        result.getMetricName(), result.getColumns(), result.getRows(), question));
            }
        }
        if (result.isSuccess()) {
            trustService.enrich(result);
        }
        conversationService.appendAssistant(conversationId, result);
        if (appendUser) {
            conversationService.updateTitleIfEmpty(conversationId, question);
        }
        auditService.log(question, conversationId, result, user);
        return result;
    }

    /** 用户主动停止生成；下一次问数（同会话）会在检查点中断。 */
    public void cancel(String sessionId) {
        if (sessionId != null && !sessionId.trim().isEmpty()) {
            cancelled.add(sessionId.trim());
        }
    }

    private void checkCancelled(String sessionId) {
        if (sessionId != null && cancelled.contains(sessionId)) {
            throw new ChatBiCancelledException("已停止生成");
        }
    }

    private ChatBiAskResult doAsk(String question, String sessionId, StepListener listener) {
        long start = System.currentTimeMillis();
        ChatBiAskResult result = new ChatBiAskResult();
        result.setQuestion(question);
        result.setMode("指标API");
        result.setSessionTurn(sessionTurn(sessionId));

        listener.onStep("metadata", "已加载语义资产(" + cache.getMetrics().size() + "个指标,"
                + cache.getApis().size() + "个API)");
        checkCancelled(sessionId);

        // 0. 统一意图判定：精准指标优先；明确追问才先走会话结果表。
        ChatBiSemanticRouter.RouteDecision decision = semanticRouter.route(question, CANDIDATE_SCAN);
        checkCancelled(sessionId);
        result.setConfidenceLevel(decision.getLevel().name());
        if (decision.getScore() > 0) {
            result.setMatchScore(decision.getScore());
        }
        boolean direct = decision.getLevel() == ChatBiSemanticRouter.RouteDecision.Level.DIRECT;
        boolean followUpLike = looksLikeTableFollowUp(question, sessionId);

        if (direct && !followUpLike) {
            logRouteDecision(sessionId, question, decision);
            result.setHitMode("精确命中");
            return executeMetric(decision.getMetric(), question, sessionId, listener, start, result);
        }

        if (followUpLike) {
            ChatBiAskResult followup = tryFollowUpAnalysis(question, sessionId, listener, start, result);
            if (followup != null) {
                // LLM 宽表路径也要回写槽位，否则“那谢鸣超呢”之后状态仍是黄俊虎
                dialogueStateService.recordFollowUp(sessionId, question, null, followup);
                routeLogService.log(sessionId, question, Collections.emptyList(),
                        null, null, "FOLLOW_UP", false);
                return followup;
            }
        }

        // 追问失败但仍精准命中指标时，回到指标主链路
        if (direct) {
            logRouteDecision(sessionId, question, decision);
            result.setHitMode("精确命中");
            return executeMetric(decision.getMetric(), question, sessionId, listener, start, result);
        }

        logRouteDecision(sessionId, question, decision);

        // 路由未命中后，再用规则补一次会话追问（不调用 LLM）
        ChatBiAskResult ruleFollow = tryRuleFollowUp(question, sessionId, listener, start, result);
        if (ruleFollow != null) {
            routeLogService.log(sessionId, question, Collections.emptyList(),
                    null, null, "RULE_FOLLOW_UP", false);
            return ruleFollow;
        }

        // 2. 澄清
        if (decision.getLevel() == ChatBiSemanticRouter.RouteDecision.Level.CLARIFY) {
            ChatBiSemMetric metric = decision.getMetric();
            if (!"API".equalsIgnoreCase(metric.getSource())
                    && !"SQL".equalsIgnoreCase(metric.getSource())) {
                return notIntegrated(metric, listener, start, result);
            }
            List<String> missing = decision.getMissingSlots();
            List<ChatBiAskResult.MetricCandidate> card = new ArrayList<>();
            card.add(semanticRouter.toCandidate(metric, decision.getScore(), decision.getMatchedTerm()));

            result.setSuccess(false);
            result.setElapsedMs(System.currentTimeMillis() - start);
            result.setCandidates(card);
            result.setMissingSlots(missing);
            result.setHitMode("待澄清");
            result.setError("已定位到指标「" + metric.getMetricName() + "」"
                    + (missing.isEmpty() ? "，请确认口径后点击查询"
                    : "，还需补充：" + String.join("、", missing) + "。可点击示例问法直接查询")
                    + (metric.getUnit() != null ? "（单位：" + metric.getUnit() + "）" : ""));
            listener.onStep("route", "命中指标[" + metric.getMetricName() + "]但口径不完整，已生成澄清卡片");
            return result;
        }

        // 2.5 大模型兜底：规则未直连时，在已登记指标目录内选一个（不生成/执行 SQL）
        if (llmRouter.isAvailable()) {
            listener.onStep("llm", "规则未直连，正在用大模型在已登记指标中辅助匹配...");
            // LLM 只看混合召回 TopK，不再扫描全量指标目录
            ChatBiLlmRouter.Pick llmPick = llmRouter.pick(question,
                    metricRecallService.recall(question, 10), historyOf(sessionId));
            if (llmPick != null) {
                listener.onStep("llm", "大模型兜底命中指标[" + llmPick.getMetric().getMetricName()
                        + "]，置信度 " + Math.round(llmPick.getScore() * 100) + "%");
                result.setConfidenceLevel("LLM");
                result.setMatchScore(llmPick.getScore());
                result.setHitMode("大模型辅助");
                routeLogService.log(sessionId, question,
                        metricRecallService.recall(question, 50),
                        semanticRouter.candidates(question, CANDIDATE_SCAN),
                        llmPick.getMetric().getMetricCode(), llmPick.getScore(),
                        "LLM", false);
                // 大模型兜底同样必须按指标来源执行，不能把 SQL 指标错走 API
                return executeMetric(llmPick.getMetric(), question, sessionId, listener, start, result);
            }
        }

        // 3. 候选降级
        List<ChatBiAskResult.MetricCandidate> candidates = apiCandidates(decision.getCandidates());
        result.setSuccess(false);
        result.setElapsedMs(System.currentTimeMillis() - start);
        if (!candidates.isEmpty()) {
            result.setCandidates(candidates);
            result.setHitMode("候选降级");
            result.setCandidateScore(candidates.get(0).getScore());
            result.setError("未找到可直达的指标，已推荐 " + candidates.size() + " 个相似指标，点击即可查询");
            listener.onStep("route", "未命中指标，已给出" + candidates.size() + "个相似指标供选择");
        } else {
            result.setHitMode("未命中");
            result.setError("暂未找到匹配的指标，请换个说法；如确需该指标，请联系数据负责人接入指标平台API");
            listener.onStep("route", "未找到匹配指标");
        }
        return result;
    }

    private void logRouteDecision(String sessionId, String question,
                                  ChatBiSemanticRouter.RouteDecision decision) {
        List<ChatBiAskResult.MetricCandidate> routeCandidates = semanticRouter.candidates(question, CANDIDATE_SCAN);
        routeLogService.log(sessionId, question,
                metricRecallService.recall(question, 50), routeCandidates,
                decision.getMetric() == null ? null : decision.getMetric().getMetricCode(),
                decision.getScore(), decision.getLevel().name(),
                decision.getLevel() == ChatBiSemanticRouter.RouteDecision.Level.CLARIFY);
    }

    /** 按指标来源执行：API 走指标平台，SQL 走受控模板，未接入返回明确提示。 */
    private ChatBiAskResult executeMetric(ChatBiSemMetric metric, String question, String sessionId,
                                           StepListener listener, long start, ChatBiAskResult result) {
        ChatBiAskResult out;
        if ("API".equalsIgnoreCase(metric.getSource())) {
            out = askViaApi(metric, question, sessionId, listener, start, result);
        } else if ("SQL".equalsIgnoreCase(metric.getSource())) {
            out = askViaSql(metric, question, sessionId, listener, start, result);
        } else {
            out = notIntegrated(metric, listener, start, result);
        }
        if (out != null && out.isSuccess()) {
            dialogueStateService.recordMetric(sessionId, question, metric);
            avicit.form.chatbi.entity.ChatBiDialogueState state = dialogueStateService.get(sessionId);
            if (state != null) {
                out.setActiveMetricVersion(state.getActiveMetricVersion());
            }
        }
        return out;
    }

    private ChatBiAskResult notIntegrated(ChatBiSemMetric metric, StepListener listener,
                                          long start, ChatBiAskResult result) {
        result.setSuccess(false);
        result.setElapsedMs(System.currentTimeMillis() - start);
        result.setHitMode("未接入");
        result.setError("指标「" + metric.getMetricName() + "」已在指标字典中定义，但尚未接入指标平台API，暂无法查询"
                + (metric.getDataOwner() != null ? "，请联系 " + metric.getDataOwner() + " 接入" : ""));
        listener.onStep("route", "命中指标[" + metric.getMetricName() + "]，但该指标未接入指标平台API");
        return result;
    }

    private List<ChatBiAskResult.MetricCandidate> apiCandidates(List<ChatBiAskResult.MetricCandidate> scored) {
        List<ChatBiAskResult.MetricCandidate> list = new ArrayList<>();
        for (ChatBiAskResult.MetricCandidate c : scored) {
            // 候选降级必须同时展示 API 和 SQL 指标，不能只展示 API
            if ("API".equalsIgnoreCase(c.getSource())
                    || "SQL".equalsIgnoreCase(c.getSource())) {
                list.add(c);
                if (list.size() >= MAX_CANDIDATES) {
                    break;
                }
            }
        }
        return list;
    }

    private ChatBiAskResult askViaApi(ChatBiSemMetric metric, String question, String sessionId,
                                      StepListener listener, long start, ChatBiAskResult result) {
        listener.onStep("route", "命中指标平台指标[" + metric.getMetricName()
                + "]，直连指标API获取权威口径(免SQL生成)");
        checkCancelled(sessionId);
        listener.onStep("executing", "正在调用指标平台接口...");

        String cacheKey = (metric.getMetricCode() == null ? metric.getMetricName() : metric.getMetricCode())
                + "|" + (question == null ? "" : question.trim());
        CachedApiOutcome cached = metricCache.get(cacheKey);
        ChatBiApiExecutor.ApiOutcome outcome;
        boolean fromCache = false;
        String cacheNote = null;
        if (cached != null && System.currentTimeMillis() - cached.time <= METRIC_CACHE_TTL_MS) {
            outcome = cached.outcome;
            fromCache = true;
            cacheNote = "命中60秒指标缓存";
            listener.onStep("executing", "命中60秒缓存，复用最近一次指标结果");
        } else {
            try {
                outcome = apiExecutor.execute(metric, question,
                        dialogueStateService.effectiveParams(sessionId, question));
                metricCache.put(cacheKey, new CachedApiOutcome(outcome, System.currentTimeMillis()));
            } catch (RuntimeException e) {
                if (cached != null) {
                    outcome = cached.outcome;
                    fromCache = true;
                    cacheNote = "指标接口异常，已回退最近一次缓存";
                    listener.onStep("retry", "指标接口调用失败，回退最近一次缓存结果");
                } else {
                    throw e;
                }
            }
        }
        checkCancelled(sessionId);

        result.setMode("指标API");
        result.setFromCache(fromCache);
        result.setCacheNote(cacheNote);
        result.setApiEndpoint(metric.getEndpoint());
        result.setDimensions(metric.getDimensions());
        result.setMetricCode(metric.getMetricCode());
        result.setMetricName(metric.getMetricName());
        result.setDataOwner(metric.getDataOwner());
        result.setDataFreshness(metric.getFreshness());
        result.setDataAsOf(nowText());
        List<String> caliber = new ArrayList<>();
        if (isPresent(metric.getUnit())) {
            caliber.add("单位 " + metric.getUnit());
        }
        if (isPresent(metric.getFreshness())) {
            caliber.add("时效 " + metric.getFreshness());
        }
        if (isPresent(metric.getDataOwner())) {
            caliber.add("口径负责人 " + metric.getDataOwner());
        }
        result.setThought("指标[" + metric.getMetricName() + "]由指标平台API提供权威口径"
                + (metric.getDescription() != null ? ": " + metric.getDescription() : "")
                + "，无需生成SQL。"
                + (caliber.isEmpty() ? "" : "口径说明：" + String.join("，", caliber) + "。")
                + ("大模型辅助".equals(result.getHitMode())
                    ? " 本次指标由大模型在已登记指标中辅助匹配，数据仍来自指标平台API。" : ""));
        result.setTitle(question);
        result.setColumns(outcome.columns);
        result.setRows(outcome.rows);
        result.setRowCount(outcome.rows.size());
        result.setChartType(chartAdvisor.decide(outcome.columns, outcome.rows));
        result.setSuccess(true);
        result.setAttempts(1);
        result.setElapsedMs(System.currentTimeMillis() - start);
        if (outcome.rows.isEmpty()) {
            result.setSummary("查询结果为空，请检查筛选条件、时间范围或数据时效。");
        }

        // 同环比
        attachApiCompare(result, metric, outcome);

        // 二次分析
        ChatBiResultAnalyzer.Analysis analysis =
                resultAnalyzer.analyze(question, outcome.columns, outcome.rows, false);
        if (analysis != null) {
            result.setThought(result.getThought() + " 本次问法含分析意图(" + trimNote(analysis.getNote())
                    + ")，已对接口返回数据二次分析。");
            result.setColumns(analysis.getColumns());
            result.setRows(analysis.getRows());
            result.setRowCount(analysis.getRows().size());
            if (analysis.getChartType() != null) {
                result.setChartType(analysis.getChartType());
            } else {
                result.setChartType(chartAdvisor.decide(analysis.getColumns(), analysis.getRows()));
            }
            if (result.getCompareLabel() != null) {
                result.setCompareLabel(null);
                result.setPrevValue(null);
                result.setChangePct(null);
            }
        }

        recordApiTurn(sessionId, question, result.getTitle(), outcome.columns, outcome.rows);
        recordApiData(sessionId, metric.getMetricCode(), outcome.columns, outcome.rows);

        listener.onStep("done", "指标API返回" + outcome.rows.size() + "行数据");
        return result;
    }

    /** SQL 模板来源：执行人工审核过的只读 SQL，不生成 SQL。 */
    private ChatBiAskResult askViaSql(ChatBiSemMetric metric, String question, String sessionId,
                                      StepListener listener, long start, ChatBiAskResult result) {
        listener.onStep("route", "命中数仓SQL指标[" + metric.getMetricName()
                + "]，执行已审核的SQL模板（不生成SQL）");
        checkCancelled(sessionId);
        listener.onStep("executing", "正在执行数仓SQL模板...");
        ChatBiApiExecutor.ApiOutcome outcome = sqlExecutor.execute(metric,
                dialogueStateService.effectiveParams(sessionId, question));
        checkCancelled(sessionId);

        result.setMode("数仓SQL");
        result.setConfidenceLevel("SQL");
        result.setMetricCode(metric.getMetricCode());
        result.setMetricName(metric.getMetricName());
        result.setDimensions(metric.getDimensions());
        result.setDataOwner(metric.getDataOwner());
        result.setDataFreshness(metric.getFreshness());
        result.setDataAsOf(nowText());
        result.setSql(metric.getExpr());
        result.setSourceTable(extractFromTable(metric.getExpr()));
        result.setAnalysisScope("数仓SQL · " + outcome.rows.size() + " 行");
        result.setTitle(question);
        result.setColumns(outcome.columns);
        result.setRows(outcome.rows);
        result.setRowCount(outcome.rows.size());
        result.setChartType(chartAdvisor.decide(outcome.columns, outcome.rows));
        result.setSuccess(true);
        result.setAttempts(1);
        result.setElapsedMs(System.currentTimeMillis() - start);
        if (outcome.rows.isEmpty()) {
            result.setSummary("查询结果为空，请检查筛选条件、时间范围或数据时效。");
        }

        List<String> caliber = new ArrayList<>();
        if (isPresent(metric.getUnit())) {
            caliber.add("单位 " + metric.getUnit());
        }
        if (isPresent(metric.getFreshness())) {
            caliber.add("时效 " + metric.getFreshness());
        }
        if (isPresent(metric.getDataOwner())) {
            caliber.add("口径负责人 " + metric.getDataOwner());
        }
        result.setThought("指标[" + metric.getMetricName() + "]由数仓SQL模板提供"
                + (metric.getDescription() != null ? "：" + metric.getDescription() : "")
                + "。"
                + (caliber.isEmpty() ? "" : "口径说明：" + String.join("，", caliber) + "。"));

        ChatBiResultAnalyzer.Analysis analysis =
                resultAnalyzer.analyze(question, outcome.columns, outcome.rows, false);
        if (analysis != null) {
            result.setSummary(analysis.getSummary());
            result.setColumns(analysis.getColumns());
            result.setRows(analysis.getRows());
            result.setRowCount(analysis.getRows().size());
            result.setChartType(analysis.getChartType() != null
                    ? analysis.getChartType()
                    : chartAdvisor.decide(analysis.getColumns(), analysis.getRows()));
            result.setThought(result.getThought() + " 本次问法含分析意图("
                    + trimNote(analysis.getNote()) + ")。");
        }

        recordApiTurn(sessionId, question, result.getTitle(), outcome.columns, outcome.rows);
        recordApiData(sessionId, metric.getMetricCode(), outcome.columns, outcome.rows);
        listener.onStep("done", "数仓SQL返回" + outcome.rows.size() + "行数据");
        return result;
    }

    /** 仅规则追问：用于语义路由未命中后，补“单位负责人是谁/方差”等无明确追问词的问题，不调用 LLM。 */
    private ChatBiAskResult tryRuleFollowUp(String question, String sessionId,
                                            StepListener listener, long start, ChatBiAskResult result) {
        ChatBiResultAnalyzer.Analysis a = null;
        ChatTurn src = null;
        Map<String, String> inherited = dialogueStateService.effectiveFilters(sessionId, question);
        String analysisQuestion = dialogueStateService.inheritQuestion(sessionId, question);
        for (ChatTurn t : followUpTables(question, sessionId)) {
            if (t.getApiColumns() == null || t.getApiRows() == null || t.getApiRows().isEmpty()) {
                continue;
            }
            List<List<Object>> scoped = applyStateFilters(sessionId, t.getApiColumns(), t.getApiRows(), inherited);
            a = resultAnalyzer.analyze(analysisQuestion, t.getApiColumns(), scoped, true);
            if (a == null) {
                a = compilePlan(analysisQuestion, t.getApiColumns(), scoped);
            }
            if (a != null) {
                src = t;
                break;
            }
        }
        if (a == null) {
            return null;
        }
        listener.onStep("route", "识别到对会话中指标数据的分析意图，直接在已返回结果上计算(免重复调用接口)");
        result.setHitMode("追问分析");
        result.setMode("会话分析");
        result.setAnalysisScope("会话中指标数据 · " + src.getApiRows().size() + " 行");
        result.setPlanNote(a.getNote());
        result.setDataAsOf(nowText());
        if (a.getSummary() != null && !a.getSummary().trim().isEmpty()) {
            result.setSummary(a.getSummary());
        }
        result.setThought("基于本轮会话指标数据已返回的" + src.getApiRows().size()
                + "行数据二次分析：" + trimNote(a.getNote()));
        result.setTitle(question);
        result.setColumns(a.getColumns());
        result.setRows(a.getRows());
        result.setRowCount(a.getRows().size());
        result.setChartType(a.getChartType() != null ? a.getChartType()
                : chartAdvisor.decide(a.getColumns(), a.getRows()));
        result.setSuccess(true);
        result.setAttempts(1);
        result.setElapsedMs(System.currentTimeMillis() - start);
        recordApiTurn(sessionId, question, result.getTitle(), src.getApiColumns(), src.getApiRows());
        dialogueStateService.recordFollowUp(sessionId, question, src.getTableId(), result);
        listener.onStep("done", "分析完成，返回" + a.getRows().size() + "行数据");
        return result;
    }

    private ChatBiAskResult tryFollowUpAnalysis(String question, String sessionId, StepListener listener,
                                                long start, ChatBiAskResult result) {
        List<ChatTurn> history = historyOf(sessionId);
        if ((history == null || history.isEmpty()) && !sessionApiData.containsKey(sessionId)) {
            return null;
        }
        // 多表关联/合并必须由模型生成 T1/T2 计划，不能先被规则“合计/去重”截走
        String q = question == null ? "" : question;
        if (q.matches(".*(关联|合并|联表|跨指标|两个表|join|union).*")) {
            return analyzeWideTable(question, sessionId, history, listener, start, result);
        }
        ChatBiResultAnalyzer.Analysis a = null;
        ChatTurn src = null;
        Map<String, String> inherited = dialogueStateService.effectiveFilters(sessionId, question);
        String analysisQuestion = dialogueStateService.inheritQuestion(sessionId, question);
        for (ChatTurn t : followUpTables(question, sessionId)) {
            if (t.getApiColumns() == null || t.getApiRows() == null || t.getApiRows().isEmpty()) {
                continue;
            }
            List<List<Object>> scoped = applyStateFilters(sessionId, t.getApiColumns(), t.getApiRows(), inherited);
            a = resultAnalyzer.analyze(analysisQuestion, t.getApiColumns(), scoped, true);
            if (a == null) {
                a = compilePlan(analysisQuestion, t.getApiColumns(), scoped);
            }
            if (a != null) {
                src = t;
                break;
            }
        }
        if (a == null) {
            // 规则分析无法处理时，交给大模型在「已返回宽表」上生成结构化计划（内存执行，不生成 SQL）
            return analyzeWideTable(question, sessionId, history, listener, start, result);
        }
        listener.onStep("route", "识别到对会话中指标数据的分析意图，直接在已返回结果上计算(免重复调用接口)");
        result.setHitMode("追问分析");
        result.setMode("会话分析");
        result.setAnalysisScope("会话中指标数据 · " + src.getApiRows().size() + " 行");
        result.setPlanNote(a.getNote());
        result.setDataAsOf(nowText());
        if (a.getSummary() != null && !a.getSummary().trim().isEmpty()) {
            result.setSummary(a.getSummary());
        }
        result.setThought("基于本轮会话指标数据已返回的" + src.getApiRows().size()
                + "行数据二次分析：" + trimNote(a.getNote()));
        result.setTitle(question);
        result.setColumns(a.getColumns());
        result.setRows(a.getRows());
        result.setRowCount(a.getRows().size());
        if (a.getChartType() != null) {
            result.setChartType(a.getChartType());
        } else {
            result.setChartType(chartAdvisor.decide(a.getColumns(), a.getRows()));
        }
        result.setSuccess(true);
        result.setAttempts(1);
        result.setElapsedMs(System.currentTimeMillis() - start);
        recordApiTurn(sessionId, question, result.getTitle(), src.getApiColumns(), src.getApiRows());
        dialogueStateService.recordFollowUp(sessionId, question, src.getTableId(), result);
        listener.onStep("done", "分析完成，返回" + a.getRows().size() + "行数据");
        return result;
    }

    /** 是否像「对已有结果表的追问」：有缓存表，且带指代词，或“分析动词 + 列名”。 */
    private boolean looksLikeTableFollowUp(String question, String sessionId) {
        // 追问规则不依赖大模型：LLM 关闭时也应优先使用已返回结果表
        if (sessionId == null || sessionId.isEmpty()) {
            return false;
        }
        ChatTurn best = pickSourceTable(question, sessionId);
        if (best == null) {
            return false;
        }
        String q = question == null ? "" : question;
        boolean joinCue = q.matches(".*(关联|合并|联表|跨指标|两个表|join|union).*");
        if (joinCue) {
            return orderedApiData(question, sessionId).size() >= 2;
        }
        if (q.matches(".*(它|这个|该|那|呢|再|上面|刚才).*")) {
            return true;
        }
        boolean cue = q.matches(".*(按|排列|排序|筛选|过滤|只看|统计|汇总|分组|占比|分布|排名|对比|相比"
                + "|几条|几项|几件|多少次|多少个|多少条|有多少|数量"
                + "|环比|同比|透视|中位数|分位数|标准差|累计|移动平均|滚动|滞后"
                + "|异常|离群|偏离|关联|合并|联表|跨指标|两个表"
                + "|从高到低|从低到高|前\\d+|最高|最低|最大|最小|最多|最少|最长|最短|平均|合计).*");
        return cue && containsColumn(q, best);
    }

    /** 旧规则分析器失败时，尝试通用规则编译器；仍失败再走 LLM。 */
    private ChatBiResultAnalyzer.Analysis compilePlan(String question, List<String> columns,
                                                       List<List<Object>> rows) {
        ChatBiPlanCompiler.Compiled compiled = planCompiler.compile(question, columns, rows);
        if (compiled == null) {
            return null;
        }
        return new ChatBiResultAnalyzer.Analysis(compiled.getColumns(), compiled.getRows(),
                compiled.getNote(), "table");
    }

    /** 状态筛选通过通用 QueryPlan/PlanExecutor 执行，失败时保留原表。 */
    private List<List<Object>> applyStateFilters(String sessionId, List<String> columns,
                                                 List<List<Object>> rows, Map<String, String> filters) {
        avicit.form.dataqa.engine.QueryPlan plan =
                dialoguePlanService.buildFilterPlan("dialogue", columns, filters);
        if (plan != null && !plan.getSteps().isEmpty()) {
            dialogueStateService.recordPlan(sessionId, plan);
        }
        return dialoguePlanService.applyFilters(plan, "dialogue", columns, rows);
    }

    /** 追问时优先分析“列名最匹配问题”的会话表，避免总是取最新派生表。 */
    private List<ChatTurn> followUpTables(String question, String sessionId) {
        List<ChatTurn> all = orderedApiData(question, sessionId);
        ChatTurn preferred = pickSourceTable(question, sessionId);
        if (preferred != null) {
            all.remove(preferred);
            all.add(0, preferred);
        }
        return all;
    }

    /** 选与问题最相关的缓存表：完整列名命中 3 分、部分列名命中 1 分，其次取最近一张。 */
    private ChatTurn pickSourceTable(String question, String sessionId) {
        List<ChatTurn> tables = orderedApiData(question, sessionId);
        if (tables.isEmpty()) {
            return null;
        }
        String q = question == null ? "" : question;
        String activeMetric = dialogueStateService.activeMetricCode(sessionId);
        ChatTurn best = null;
        int bestScore = -1;
        for (ChatTurn t : tables) {
            if (t.getApiColumns() == null || t.getApiColumns().isEmpty()
                    || t.getApiRows() == null || t.getApiRows().isEmpty()) {
                continue;
            }
            int score = 0;
            // 当前会话活跃指标优先，避免多张派生表时选错
            if (activeMetric != null && activeMetric.equals(t.getTableId())) {
                score += 8;
            }
            for (String c : t.getApiColumns()) {
                if (c == null || c.length() < 2) {
                    continue;
                }
                if (q.contains(c)) {
                    score += 3;
                } else if (partialColumnMatch(q, c)) {
                    score += 1;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = t;
            }
        }
        return best;
    }

    private static boolean containsColumn(String question, ChatTurn table) {
        if (table == null || table.getApiColumns() == null) {
            return false;
        }
        for (String c : table.getApiColumns()) {
            if (c != null && c.length() >= 2
                    && (question.contains(c) || partialColumnMatch(question, c))) {
                return true;
            }
        }
        return false;
    }

    /** 列名任取 2 字片段命中问题（如“刚性计划完成率”命中“那刚性呢”）。 */
    private static boolean partialColumnMatch(String question, String column) {
        if (question == null || column == null) {
            return false;
        }
        for (int i = 0; i + 2 <= column.length(); i++) {
            String token = column.substring(i, i + 2);
            if (token.trim().isEmpty()) {
                continue;
            }
            if (question.contains(token)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 宽表追问：大模型只输出「过滤/分组/聚合/排序/取列」计划，由后端在缓存数据上执行。
     * 没有可用表、模型判定无关或计划非法时返回 null，继续走候选降级。
     */
    private ChatBiAskResult analyzeWideTable(String question, String sessionId, List<ChatTurn> history,
                                             StepListener listener, long start, ChatBiAskResult result) {
        if (tableAnalyzer == null || !llmRouter.isAvailable()) {
            return null;
        }
        ChatTurn source = pickSourceTable(question, sessionId);
        if (source == null) {
            return null;
        }
        List<ChatTurn> tables = orderedApiData(question, sessionId);
        tables.remove(source);
        tables.add(0, source);
        listener.onStep("llm", "正在用大模型分析已返回的" + tables.size() + "张宽表（源表"
                + source.getApiColumns().size() + "列 / " + source.getApiRows().size() + "行）...");
        checkCancelled(sessionId);
        ChatBiTableAnalyzer.TableResult tr = tableAnalyzer.analyze(question, source, history, tables);
        checkCancelled(sessionId);
        if (tr == null || tr.getColumns() == null || tr.getColumns().isEmpty()) {
            return null;
        }
        // 低置信度计划不直接执行，交给候选/规则回退（执行器已前置拦截，这里保留双保险）
        if (tr.getConfidence() != null && tr.getConfidence() < 0.4D) {
            listener.onStep("retry", "大模型计划置信度较低(" + tr.getConfidence() + ")，已回退");
            return null;
        }

        result.setHitMode("大模型分析");
        result.setMode("会话分析");
        result.setConfidenceLevel("LLM");
        result.setAnalysisScope("会话结果表 · " + tr.getRows().size() + " 行");
        result.setPlanNote(tr.getNote());
        result.setPlanJson(tr.getPlanJson());
        result.setLlmConfidence(tr.getConfidence());
        result.setSourceTable(source.getTableId());
        result.setDataAsOf(nowText());
        result.setThought("基于会话中指标数据返回的" + source.getApiRows().size()
                + "行宽表，由大模型生成分析计划并在内存执行"
                + (isPresent(tr.getNote()) ? "：" + tr.getNote() : "。"));
        result.setTitle(tr.getTitle());
        result.setColumns(tr.getColumns());
        result.setRows(tr.getRows());
        result.setRowCount(tr.getRows().size());
        result.setChartType(tr.getChartType());
        result.setSuccess(true);
        result.setAttempts(1);
        result.setElapsedMs(System.currentTimeMillis() - start);
        // 分析结果继续作为会话表缓存，支持下一轮继续追问
        recordApiTurn(sessionId, question, tr.getTitle(), tr.getColumns(), tr.getRows());
        recordApiData(sessionId, "__LLM_TABLE__", tr.getColumns(), tr.getRows());
        listener.onStep("done", "大模型分析完成，返回" + tr.getRows().size() + "行数据");
        return result;
    }

    private static String extractFromTable(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return null;
        }
        Matcher m = Pattern.compile("(?i)\\bfrom\\s+([A-Za-z0-9_.$#\"]+)").matcher(sql);
        return m.find() ? m.group(1).replace("\"", "") : null;
    }

    private static String nowText() {
        return java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private static String trimNote(String note) {
        if (note == null) {
            return "";
        }
        String n = note.trim();
        return n.endsWith("。") ? n.substring(0, n.length() - 1) : n;
    }

    private static boolean isPresent(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private void attachApiCompare(ChatBiAskResult result, ChatBiSemMetric metric,
                                  ChatBiApiExecutor.ApiOutcome outcome) {
        try {
            if (outcome.rows.size() != 1 || outcome.rows.get(0).isEmpty()) {
                return;
            }
            List<Object> row = outcome.rows.get(0);
            Double cur = toDouble(row.get(row.size() - 1));
            if (cur == null) {
                return;
            }
            YearMonth month = YearMonth.parse(outcome.month);
            ChatBiApiExecutor.ApiOutcome prevOutcome =
                    apiExecutor.executeAt(metric, month.minusMonths(1).toString());
            if (prevOutcome.rows.size() != 1 || prevOutcome.rows.get(0).isEmpty()) {
                return;
            }
            List<Object> prevRow = prevOutcome.rows.get(0);
            Double prev = toDouble(prevRow.get(prevRow.size() - 1));
            applyCompare(result, cur, prev, "较上月");
        } catch (Exception e) {
            log.debug("ChatBI metric compare skipped: {}", e.getMessage());
        }
    }

    private static void applyCompare(ChatBiAskResult result, Double cur, Double prev, String label) {
        if (cur == null || prev == null || prev == 0) {
            return;
        }
        result.setCompareLabel(label);
        result.setPrevValue(prev);
        result.setChangePct((cur - prev) / Math.abs(prev) * 100.0);
    }

    private static Double toDouble(Object v) {
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            try {
                return Double.parseDouble(((String) v).trim().replace(",", ""));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 规则异常检测：数值列中偏离均值 ≥2.5 个标准差的第一条记录。
     * 样本少于 8 行或标准差为 0 时跳过，避免小样本误报。
     */
    private static String detectAnomalies(List<String> columns, List<List<Object>> rows) {
        if (columns == null || rows == null || rows.size() < 8 || columns.size() < 2) {
            return null;
        }
        for (int c = 0; c < columns.size(); c++) {
            List<Double> values = new ArrayList<>();
            for (List<Object> row : rows) {
                if (row != null && c < row.size()) {
                    Double d = toDouble(row.get(c));
                    if (d != null) {
                        values.add(d);
                    }
                }
            }
            if (values.size() < 8) {
                continue;
            }
            double sum = 0D;
            for (Double v : values) {
                sum += v;
            }
            double mean = sum / values.size();
            double sq = 0D;
            for (Double v : values) {
                sq += (v - mean) * (v - mean);
            }
            double sd = Math.sqrt(sq / values.size());
            if (sd < 1e-9) {
                continue;
            }
            for (int r = 0; r < rows.size(); r++) {
                List<Object> row = rows.get(r);
                if (row == null || c >= row.size()) {
                    continue;
                }
                Double v = toDouble(row.get(c));
                if (v == null) {
                    continue;
                }
                double z = (v - mean) / sd;
                if (Math.abs(z) >= 2.5D) {
                    String dim = firstTextValue(columns, row);
                    return "列「" + columns.get(c) + "」的"
                            + (dim == null ? "" : dim + " ")
                            + "值 " + trimNumber(v) + " 明显偏离均值 " + trimNumber(mean)
                            + "（" + String.format(java.util.Locale.ROOT, "%.1f", Math.abs(z)) + " 个标准差）";
                }
            }
        }
        return null;
    }

    private static String firstTextValue(List<String> columns, List<Object> row) {
        for (int i = 0; i < columns.size() && i < row.size(); i++) {
            Object v = row.get(i);
            if (v instanceof String && toDouble(v) == null) {
                String s = ((String) v).trim();
                if (!s.isEmpty()) {
                    return "「" + columns.get(i) + "=" + s + "」";
                }
            }
        }
        return null;
    }

    private static String trimNumber(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) {
            return String.valueOf((long) v);
        }
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    // ================= 会话历史 =================

    private int sessionTurn(String sessionId) {
        if (sessionId == null || sessionId.isEmpty()) {
            return 1;
        }
        synchronized (sessions) {
            Deque<ChatTurn> dq = sessions.get(sessionId);
            return dq == null ? 1 : dq.size() + 1;
        }
    }

    private List<ChatTurn> historyOf(String sessionId) {
        if (sessionId == null || sessionId.isEmpty()) {
            return null;
        }
        synchronized (sessions) {
            Deque<ChatTurn> dq = sessions.get(sessionId);
            if (dq == null || dq.isEmpty()) {
                return null;
            }
            return new ArrayList<>(dq);
        }
    }

    private void recordApiTurn(String sessionId, String question, String title,
                               List<String> columns, List<List<Object>> rows) {
        if (sessionId == null || sessionId.isEmpty()) {
            return;
        }
        recordTurn(sessionId, new ChatTurn(question, null, title, columns, rows));
    }

    private void recordApiData(String sessionId, String metricCode,
                               List<String> columns, List<List<Object>> rows) {
        if (sessionId == null || sessionId.isEmpty() || metricCode == null) {
            return;
        }
        LinkedHashMap<String, ChatTurn> data;
        synchronized (sessionApiData) {
            data = sessionApiData.get(sessionId);
            if (data == null) {
                data = new LinkedHashMap<>();
                sessionApiData.put(sessionId, data);
            }
        }
        synchronized (data) {
            String key = metricCode;
            if (key == null || key.trim().isEmpty()) {
                key = "__TABLE__";
            }
            // 派生表保留多张，用稳定 ID 区分；指标表仍按指标编码覆盖最新结果
            if (key.startsWith("__LLM_TABLE__")) {
                key = "__LLM_TABLE__#" + tableSeq.incrementAndGet();
            }
            data.put(key, new ChatTurn(null, null, null, columns, rows, key));
            while (data.size() > props.getSession().getApiCachePerSession()) {
                String eldest = data.keySet().iterator().next();
                data.remove(eldest);
            }
        }
    }

    private List<ChatTurn> orderedApiData(String question, String sessionId) {
        LinkedHashMap<String, ChatTurn> data;
        synchronized (sessionApiData) {
            data = sessionApiData.get(sessionId);
        }
        List<ChatTurn> all = new ArrayList<>();
        if (data == null || data.isEmpty()) {
            return all;
        }
        synchronized (data) {
            all.addAll(data.values());
        }
        Collections.reverse(all);
        String q = question == null ? "" : question;
        if (q.contains("月") || q.contains("趋势") || q.contains("走势") || q.contains("变化")) {
            ChatTurn ts = null;
            for (ChatTurn t : all) {
                if (isMonthlyFirstCol(t)) {
                    ts = t;
                    break;
                }
            }
            if (ts != null) {
                all.remove(ts);
                all.add(0, ts);
            }
        }
        return all;
    }

    private static boolean isMonthlyFirstCol(ChatTurn t) {
        if (t.getApiRows() == null || t.getApiRows().isEmpty() || t.getApiRows().get(0).isEmpty()) {
            return false;
        }
        return String.valueOf(t.getApiRows().get(0).get(0)).matches("20\\d{2}-\\d{2}");
    }

    private void recordTurn(String sessionId, ChatTurn turn) {
        synchronized (sessions) {
            Deque<ChatTurn> dq = sessions.get(sessionId);
            if (dq == null) {
                dq = new ArrayDeque<>();
                sessions.put(sessionId, dq);
            }
            dq.addFirst(turn);
            while (dq.size() > props.getSession().getHistoryTurns()) {
                dq.removeLast();
            }
        }
    }

    public void clearHistory(String sessionId) {
        if (sessionId != null && !sessionId.isEmpty()) {
            sessions.remove(sessionId);
            sessionApiData.remove(sessionId);
        }
    }

    /** 基于已落库的回答结果生成结论摘要（只做文本总结，不参与取数）。 */
    public String summarize(Long messageId, ChatBiUser user) {
        if (!llmRouter.isAvailable()) {
            throw new IllegalStateException("未启用大模型，请先在系统设置中配置并开启");
        }
        ChatBiMessage message = conversationService.requireMessage(messageId, user.getUserId());
        ChatBiAskResult result;
        try {
            result = message.getResultJson() == null ? null
                    : objectMapper.readValue(message.getResultJson(), ChatBiAskResult.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("消息结果解析失败");
        }
        if (result == null || !result.isSuccess()
                || result.getRows() == null || result.getRows().isEmpty()) {
            throw new IllegalArgumentException("该条回答没有可总结的数据");
        }

        String system = "你是数据分析助手。只能依据给定表格内容总结，不得编造或补充表格外数据；"
                + "用2~3句话指出关键数值、极值或异常；不确定时明确说明。不要输出SQL或Markdown表格。";
        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("问题：").append(result.getQuestion()).append('\n');
        userPrompt.append("列：").append(String.join("、", result.getColumns())).append('\n');
        userPrompt.append("行数：").append(result.getRows().size()).append('\n');
        if (isPresent(result.getAnomalyNote())) {
            userPrompt.append("规则异常提示：").append(result.getAnomalyNote()).append('\n');
        }
        userPrompt.append("数据（最多30行，制表符分隔）：\n");
        userPrompt.append(String.join("\t", result.getColumns())).append('\n');
        int max = Math.min(30, result.getRows().size());
        for (int i = 0; i < max; i++) {
            List<Object> row = result.getRows().get(i);
            List<String> cells = new ArrayList<>();
            for (Object v : row) {
                String s = v == null ? "" : String.valueOf(v);
                cells.add(s.length() > 60 ? s.substring(0, 60) + "…" : s);
            }
            userPrompt.append(String.join("\t", cells)).append('\n');
        }
        userPrompt.append("请给出结论。");

        String summary;
        ChatBiLlmContext.set(message.getConversationId(), user == null ? null : user.getUserId());
        try {
            summary = llmRouter.summarize(system, userPrompt.toString());
        } finally {
            ChatBiLlmContext.clear();
        }
        if (!isPresent(summary)) {
            throw new IllegalStateException("大模型未返回结论");
        }
        String clean = summary.trim();
        result.setSummary(clean);
        conversationService.updateAssistantResult(messageId, result);
        return clean;
    }

    /** 供 /summary 使用：当前语义资产规模。 */
    public int metricCount() {
        return cache.getMetrics().size();
    }

    public int apiCount() {
        return cache.getApis().size();
    }
}
