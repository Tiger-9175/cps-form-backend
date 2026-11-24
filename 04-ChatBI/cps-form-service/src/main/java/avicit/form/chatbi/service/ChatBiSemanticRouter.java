package avicit.form.chatbi.service;

import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 语义路由：分级置信匹配。
 *
 * <ul>
 *   <li>DIRECT(&gt;=0.90 且槽位齐全)：直接执行；</li>
 *   <li>CLARIFY(0.60–0.90，或 &gt;=0.90 但槽位缺失)：澄清卡片；</li>
 *   <li>CANDIDATE(0.30–0.60)：只给候选；</li>
 *   <li>NONE(&lt;0.30)：未覆盖。</li>
 * </ul>
 *
 * <p>算法逐行保留源工程实现：归一化 → 判等 → 正向包含 → 字符二元组 Dice；
 * 中文词表与阈值不得改动，否则命中率会明显下降。</p>
 */
@Service
public class ChatBiSemanticRouter {

    public static final double DIRECT_MIN_SCORE = 0.90;
    public static final double CLARIFY_MIN_SCORE = 0.60;
    public static final double CANDIDATE_MIN_SCORE = 0.30;
    private static final int DEFAULT_TOP_K = 5;
    private static final int RECALL_LIMIT = 50;

    private static final Pattern TIME_INTENT = Pattern.compile(
            "本月|这个月|当月|上月|上个月|下月|下个月|今年|去年|明年|本年|年度|全年|"
                    + "季度|本季|上季|半年|近\\d+个?月|过去\\d+个?月|最近\\d+个?月|"
                    + "近\\d+天|过去\\d+天|近\\d+周|近\\d+年|"
                    + "(19|20)\\d{2}年|(19|20)\\d{2}(0[1-9]|1[0-2])|\\d{1,2}月|"
                    + "月初|月末|上旬|中旬|下旬|同比|环比|最近|近期|趋势|走势|"
                    + "每日|每天|每月|按月|按日|按周|按季|按年");

    private final ChatBiSemanticCacheService cache;
    private final ChatBiMetricCardService metricCards;
    private final ChatBiMetricRecallService recallService;
    private final ChatBiMetricPermissionService permissions;
    private final ChatBiMetricCapabilityService capabilities;

    public ChatBiSemanticRouter(ChatBiSemanticCacheService cache,
                                ChatBiMetricCardService metricCards,
                                ChatBiMetricRecallService recallService,
                                ChatBiMetricPermissionService permissions,
                                ChatBiMetricCapabilityService capabilities) {
        this.cache = cache;
        this.metricCards = metricCards;
        this.recallService = recallService;
        this.permissions = permissions;
        this.capabilities = capabilities;
    }

    public RouteDecision route(String question) {
        return route(question, DEFAULT_TOP_K);
    }

    public RouteDecision route(String question, int topK) {
        Scored best = best(question);
        if (best == null) {
            return RouteDecision.none();
        }
        List<String> missing = missingSlots(question, best.metric);
        if (best.score >= DIRECT_MIN_SCORE && missing.isEmpty()) {
            return RouteDecision.direct(best.metric, best.score, best.term);
        }
        if (best.score >= CLARIFY_MIN_SCORE) {
            return RouteDecision.clarify(best.metric, best.score, best.term, missing);
        }
        if (best.score >= CANDIDATE_MIN_SCORE) {
            return RouteDecision.candidate(best.score, best.term, candidates(question, topK));
        }
        return RouteDecision.none();
    }

    public ChatBiSemMetric match(String question) {
        RouteDecision d = route(question);
        return d.getLevel() == RouteDecision.Level.DIRECT ? d.getMetric() : null;
    }

    public List<ChatBiAskResult.MetricCandidate> candidates(String question, int topK) {
        int k = topK > 0 ? topK : DEFAULT_TOP_K;
        List<Scored> scored = new ArrayList<>();
        List<ChatBiSemMetric> recalled = recallService.recall(question, RECALL_LIMIT);
        List<ChatBiSemMetric> pool = recalled.isEmpty()
                ? capabilities.filter(permissions.filterAllowed(cache.getMetrics()), question)
                : recalled;
        for (ChatBiSemMetric m : pool) {
            Scored s = score(question, m);
            if (s != null && s.score >= CANDIDATE_MIN_SCORE) {
                scored.add(s);
            }
        }
        scored.sort((a, b) -> {
            int c = Double.compare(b.score, a.score);
            return c != 0 ? c : a.metric.getMetricName().compareTo(b.metric.getMetricName());
        });
        List<ChatBiAskResult.MetricCandidate> list = new ArrayList<>();
        for (Scored s : scored) {
            if (list.size() >= k) {
                break;
            }
            list.add(toCandidate(s));
        }
        return list;
    }

    public ChatBiAskResult.MetricCandidate toCandidate(ChatBiSemMetric metric, double score, String matchedTerm) {
        return toCandidate(new Scored(metric, score, matchedTerm));
    }

    List<String> missingSlots(String question, ChatBiSemMetric m) {
        List<String> missing = new ArrayList<>();
        if (m == null) {
            return missing;
        }
        Map<String, String> defaults = m.defaultsMap();

        // 时间范围不是必填：用户不需要每次都说“本月/今年”，默认由指标口径决定。
        // 只有用户明确要求“按维度拆分/各/分别”但没给维度时，才提示补充维度。
        String q = normalize(question);
        boolean asksBreakdown = q.contains("按") || q.contains("各")
                || q.contains("分别") || q.contains("拆分")
                || q.contains("分组") || q.contains("维度");
        Map<String, String> dims = m.dimensionsMap();
        if (!dims.isEmpty() && asksBreakdown) {
            boolean asked = mentionsAny(question, dims.keySet()) || mentionsAny(question, dims.values());
            if (!asked && !hasDimensionDefault(defaults, dims)) {
                missing.add("拆分维度");
            }
        }
        return missing;
    }

    private Scored best(String question) {
        if (question == null || question.trim().isEmpty()) {
            return null;
        }
        Scored best = null;
        List<ChatBiSemMetric> recalled = recallService.recall(question, RECALL_LIMIT);
        List<ChatBiSemMetric> pool = recalled.isEmpty()
                ? capabilities.filter(permissions.filterAllowed(cache.getMetrics()), question)
                : recalled;
        for (ChatBiSemMetric m : pool) {
            Scored s = score(question, m);
            if (s != null && (best == null || s.score > best.score)) {
                best = s;
            }
        }
        return best;
    }

    private Scored score(String question, ChatBiSemMetric m) {
        Scored best = higher(null, question, m, m.getMetricName());
        for (String syn : m.synonymsList()) {
            best = higher(best, question, m, syn);
        }
        for (String sample : m.sampleQuestionsList()) {
            best = higher(best, question, m, sample);
        }
        // 指标卡片：别名、典型问法优先于纯字面相似度
        if (m.getMetricCode() != null) {
            for (String alias : metricCards.aliases(m.getMetricCode())) {
                best = higher(best, question, m, alias);
            }
            for (String phrase : metricCards.phrases(m.getMetricCode())) {
                best = higher(best, question, m, phrase);
            }
            // 字段/维度值：有指标名匹配时加权；否则作为低置信召回来源
            double boost = 0D;
            boolean fieldHit = false;
            boolean valueHit = false;
            String matched = null;
            for (String term : metricCards.fieldTerms(m.getMetricCode())) {
                String n = normalize(term);
                if (!n.isEmpty() && normalize(question).contains(n)) {
                    boost += 0.02D;
                    fieldHit = true;
                    if (matched == null) {
                        matched = term;
                    }
                }
            }
            for (String value : metricCards.values(m.getMetricCode())) {
                String n = normalize(value);
                if (!n.isEmpty() && normalize(question).contains(n)) {
                    boost += 0.03D;
                    valueHit = true;
                    matched = value;
                }
            }
            if (best == null && (fieldHit || valueHit)) {
                double base = 0.18D + (valueHit ? 0.12D : 0D) + (fieldHit ? 0.04D : 0D);
                best = new Scored(m, Math.min(0.55D, base), matched);
            } else if (best != null && boost > 0D) {
                best = new Scored(best.metric, Math.min(1D, best.score + Math.min(0.08D, boost)), best.term);
            }
        }
        // 负样本：相似但不应命中的问法，直接压低分数
        if (m.getMetricCode() != null) {
            for (String negative : metricCards.negatives(m.getMetricCode())) {
                String n = normalize(negative);
                if (!n.isEmpty() && normalize(question).contains(n)) {
                    if (best == null) {
                        return null;
                    }
                    best = new Scored(best.metric, Math.max(0D, best.score - 0.55D), best.term);
                }
            }
        }
        if (best != null && hasTimeSeriesIntent(question) && metricHasTimeSeries(m)) {
            best = new Scored(best.metric, Math.min(1D, best.score + 0.10), best.term);
        }
        return best;
    }

    private static boolean hasTimeSeriesIntent(String question) {
        String q = normalize(question);
        return q.contains("哪个月") || q.contains("几月") || q.contains("月份")
                || q.contains("趋势") || q.contains("走势") || q.contains("变化")
                || q.contains("近几个月") || q.contains("过去半年") || q.contains("每月");
    }

    private static boolean metricHasTimeSeries(ChatBiSemMetric m) {
        if (!isBlank(m.getTimeField()) || !m.granularityList().isEmpty()) {
            return true;
        }
        for (String sample : m.sampleQuestionsList()) {
            String s = normalize(sample);
            if (s.contains("趋势") || s.contains("走势") || s.contains("月度")
                    || s.contains("近6月") || s.contains("近几个月") || s.contains("过去半年")) {
                return true;
            }
        }
        for (String syn : m.synonymsList()) {
            String s = normalize(syn);
            if (s.contains("趋势") || s.contains("走势") || s.contains("变化")) {
                return true;
            }
        }
        return false;
    }

    private static boolean mentionsAny(String question, Iterable<String> terms) {
        String q = normalize(question);
        for (String t : terms) {
            String n = normalize(t);
            if (!n.isEmpty() && q.contains(n)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasTimeDefault(Map<String, String> defaults) {
        for (Map.Entry<String, String> e : defaults.entrySet()) {
            String k = normalize(e.getKey());
            if (k.contains("时间") || k.contains("日期") || k.contains("time")
                    || k.contains("month") || k.contains("月份") || k.contains("粒度")) {
                if (isMeaningful(e.getValue())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasDimensionDefault(Map<String, String> defaults, Map<String, String> dims) {
        for (String field : dims.keySet()) {
            if (isMeaningful(defaults.get(field))) {
                return true;
            }
        }
        for (String label : dims.values()) {
            String n = normalize(label);
            for (Map.Entry<String, String> e : defaults.entrySet()) {
                if (n.equals(normalize(e.getKey())) && isMeaningful(e.getValue())) {
                    return true;
                }
            }
        }
        for (Map.Entry<String, String> e : defaults.entrySet()) {
            String k = normalize(e.getKey());
            if ((k.contains("维度") || k.contains("dim")) && isMeaningful(e.getValue())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMeaningful(String value) {
        if (value == null) {
            return false;
        }
        String v = value.trim().toLowerCase();
        return !v.isEmpty() && !"无".equals(v) && !"none".equals(v)
                && !"null".equals(v) && !"-".equals(v);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static Scored higher(Scored current, String question, ChatBiSemMetric metric, String term) {
        double s = similarity(question, term);
        if (s <= 0) {
            return current;
        }
        if (current == null || s > current.score) {
            return new Scored(metric, s, term);
        }
        return current;
    }

    static double similarity(String question, String term) {
        String q = normalize(question);
        String t = normalize(term);
        if (q.isEmpty() || t.isEmpty()) {
            return 0;
        }
        if (q.equals(t)) {
            return 1.0;
        }
        if (t.length() < 2) {
            return 0;
        }
        if (q.contains(t)) {
            return 0.88 + 0.12 * ((double) t.length() / q.length());
        }
        if (t.contains(q)) {
            return 0.70;
        }
        return 0.75 * bigramDice(q, t);
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : s.trim().toLowerCase().toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static double bigramDice(String a, String b) {
        Set<String> ga = grams(a);
        Set<String> gb = grams(b);
        if (ga.isEmpty() || gb.isEmpty()) {
            return 0;
        }
        int inter = 0;
        for (String g : ga) {
            if (gb.contains(g)) {
                inter++;
            }
        }
        return 2.0 * inter / (ga.size() + gb.size());
    }

    private static Set<String> grams(String s) {
        Set<String> set = new LinkedHashSet<>();
        if (s.length() < 2) {
            set.add(s);
            return set;
        }
        for (int i = 0; i + 2 <= s.length(); i++) {
            set.add(s.substring(i, i + 2));
        }
        return set;
    }

    private static ChatBiAskResult.MetricCandidate toCandidate(Scored s) {
        ChatBiSemMetric m = s.metric;
        ChatBiAskResult.MetricCandidate c = new ChatBiAskResult.MetricCandidate();
        c.setMetricCode(m.getMetricCode());
        c.setMetricName(m.getMetricName());
        c.setSource(m.getSource());
        c.setDomain(m.getDomain());
        c.setUnit(m.getUnit());
        c.setDescription(m.getDescription());
        c.setMatchedTerm(s.term);
        List<String> samples = m.sampleQuestionsList();
        c.setSampleQuestion(samples.isEmpty() ? null : samples.get(0));
        c.setScore(Math.round(s.score * 1000.0) / 1000.0);
        return c;
    }

    public static class RouteDecision {

        public enum Level {
            DIRECT,
            CLARIFY,
            CANDIDATE,
            NONE
        }

        private final Level level;
        private final ChatBiSemMetric metric;
        private final double score;
        private final String matchedTerm;
        private final List<String> missingSlots;
        private final List<ChatBiAskResult.MetricCandidate> candidates;

        private RouteDecision(Level level, ChatBiSemMetric metric, double score, String matchedTerm,
                              List<String> missingSlots, List<ChatBiAskResult.MetricCandidate> candidates) {
            this.level = level;
            this.metric = metric;
            this.score = Math.round(score * 1000.0) / 1000.0;
            this.matchedTerm = matchedTerm;
            this.missingSlots = missingSlots == null ? Collections.<String>emptyList() : missingSlots;
            this.candidates = candidates == null
                    ? Collections.<ChatBiAskResult.MetricCandidate>emptyList() : candidates;
        }

        static RouteDecision direct(ChatBiSemMetric metric, double score, String term) {
            return new RouteDecision(Level.DIRECT, metric, score, term,
                    Collections.<String>emptyList(), Collections.<ChatBiAskResult.MetricCandidate>emptyList());
        }

        static RouteDecision clarify(ChatBiSemMetric metric, double score, String term, List<String> missing) {
            return new RouteDecision(Level.CLARIFY, metric, score, term, missing,
                    Collections.<ChatBiAskResult.MetricCandidate>emptyList());
        }

        static RouteDecision candidate(double score, String term,
                                       List<ChatBiAskResult.MetricCandidate> candidates) {
            return new RouteDecision(Level.CANDIDATE, null, score, term,
                    Collections.<String>emptyList(), candidates);
        }

        static RouteDecision none() {
            return new RouteDecision(Level.NONE, null, 0, null,
                    Collections.<String>emptyList(), Collections.<ChatBiAskResult.MetricCandidate>emptyList());
        }

        public Level getLevel() { return level; }
        public ChatBiSemMetric getMetric() { return metric; }
        public double getScore() { return score; }
        public String getMatchedTerm() { return matchedTerm; }
        public List<String> getMissingSlots() { return missingSlots; }
        public List<ChatBiAskResult.MetricCandidate> getCandidates() { return candidates; }
    }

    private static class Scored {
        final ChatBiSemMetric metric;
        final double score;
        final String term;

        Scored(ChatBiSemMetric metric, double score, String term) {
            this.metric = metric;
            this.score = score;
            this.term = term;
        }
    }
}
