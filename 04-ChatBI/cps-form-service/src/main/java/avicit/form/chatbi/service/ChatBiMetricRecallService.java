package avicit.form.chatbi.service;

import avicit.form.chatbi.entity.ChatBiSemMetric;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 指标混合召回：精确名称/别名/问法 + 字段/值 + 中文 bigram 关键词。
 * 当前不依赖向量库；后续可在这里增加 embedding 通道。
 */
@Service
public class ChatBiMetricRecallService {

    private static final int DEFAULT_LIMIT = 50;

    private final ChatBiSemanticCacheService cache;
    private final ChatBiMetricCardService cards;
    private final ChatBiMetricPermissionService permissions;
    private final ChatBiMetricCapabilityService capabilities;
    private volatile Index index;

    public ChatBiMetricRecallService(ChatBiSemanticCacheService cache,
                                     ChatBiMetricCardService cards,
                                     ChatBiMetricPermissionService permissions,
                                     ChatBiMetricCapabilityService capabilities) {
        this.cache = cache;
        this.cards = cards;
        this.permissions = permissions;
        this.capabilities = capabilities;
    }

    public List<ChatBiSemMetric> recall(String question, int limit) {
        int top = limit <= 0 ? DEFAULT_LIMIT : limit;
        Index idx = index();
        if (idx == null || idx.metrics.isEmpty()) {
            return Collections.emptyList();
        }
        String q = normalize(question);
        Set<String> allowed = recallableCodes(idx, question);
        if (q.isEmpty()) {
            List<ChatBiSemMetric> out = new ArrayList<>();
            for (ChatBiSemMetric m : idx.metrics) {
                if (m != null && allowed.contains(m.getMetricCode())) {
                    out.add(m);
                }
            }
            return out;
        }

        Map<String, Double> score = new HashMap<>();
        // 1. 精确/包含召回：名称、别名、典型问法
        for (Map.Entry<String, Set<String>> e : idx.exact.entrySet()) {
            String term = e.getKey();
            if (q.equals(term)) {
                add(score, e.getValue(), 100D);
            } else if (term.length() >= 2 && q.contains(term)) {
                add(score, e.getValue(), 20D + Math.min(20D, term.length()));
            } else if (term.length() >= 3 && term.contains(q)) {
                add(score, e.getValue(), 8D);
            }
        }

        // 2. 字段/维度值召回
        for (Map.Entry<String, Set<String>> e : idx.valueTerms.entrySet()) {
            String term = e.getKey();
            if (term.length() >= 2 && q.contains(term)) {
                add(score, e.getValue(), 12D);
            }
        }

        // 3. 中文 bigram / 英文词召回
        Set<String> tokens = tokens(q);
        for (String token : tokens) {
            Set<String> codes = idx.tokens.get(token);
            if (codes != null) {
                add(score, codes, 1D);
            }
        }

        if (score.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> codes = new ArrayList<>(score.keySet());
        codes.sort((a, b) -> Double.compare(score.get(b), score.get(a)));
        List<ChatBiSemMetric> out = new ArrayList<>();
        for (String code : codes) {
            ChatBiSemMetric m = idx.metricsByCode.get(code);
            if (m != null && allowed.contains(code) && permissions.isAllowed(code)) {
                out.add(m);
            }
            if (out.size() >= top) {
                break;
            }
        }
        return out;
    }

    public synchronized void refresh() {
        this.index = build();
    }

    private Set<String> recallableCodes(Index idx, String question) {
        Set<String> codes = new HashSet<>();
        for (ChatBiSemMetric metric : capabilities.filter(idx.metrics, question)) {
            if (metric != null && metric.getMetricCode() != null) {
                codes.add(metric.getMetricCode());
            }
        }
        return codes;
    }

    private Index index() {
        Index current = index;
        if (current == null || current.source != cache.getMetrics()) {
            synchronized (this) {
                current = index;
                if (current == null || current.source != cache.getMetrics()) {
                    current = build();
                    index = current;
                }
            }
        }
        return current;
    }

    private Index build() {
        List<ChatBiSemMetric> metrics = cache.getMetrics();
        Index idx = new Index(metrics);
        for (ChatBiSemMetric m : metrics) {
            if (m == null || isBlank(m.getMetricCode())) {
                continue;
            }
            String code = m.getMetricCode();
            idx.metricsByCode.put(code, m);
            addTerm(idx, code, m.getMetricName());
            for (String syn : m.synonymsList()) {
                addTerm(idx, code, syn);
            }
            for (String sample : m.sampleQuestionsList()) {
                addTerm(idx, code, sample);
            }
            for (String alias : cards.aliases(code)) {
                addTerm(idx, code, alias);
            }
            for (String phrase : cards.phrases(code)) {
                addTerm(idx, code, phrase);
            }
            for (String field : cards.fieldTerms(code)) {
                addValueTerm(idx, code, field);
            }
            for (String value : cards.values(code)) {
                addValueTerm(idx, code, value);
            }
        }
        return idx;
    }

    private static void addTerm(Index idx, String code, String term) {
        String n = normalize(term);
        if (n.isEmpty()) {
            return;
        }
        idx.exact.computeIfAbsent(n, k -> new LinkedHashSet<>()).add(code);
        for (String token : tokens(n)) {
            idx.tokens.computeIfAbsent(token, k -> new LinkedHashSet<>()).add(code);
        }
    }

    private static void addValueTerm(Index idx, String code, String term) {
        String n = normalize(term);
        if (n.isEmpty()) {
            return;
        }
        idx.valueTerms.computeIfAbsent(n, k -> new LinkedHashSet<>()).add(code);
        for (String token : tokens(n)) {
            idx.tokens.computeIfAbsent(token, k -> new LinkedHashSet<>()).add(code);
        }
    }

    private static void add(Map<String, Double> score, Set<String> codes, double value) {
        if (codes == null) {
            return;
        }
        for (String code : codes) {
            score.merge(code, value, Double::sum);
        }
    }

    private static Set<String> tokens(String text) {
        Set<String> set = new LinkedHashSet<>();
        String s = normalize(text);
        if (s.isEmpty()) {
            return set;
        }
        if (s.length() == 1) {
            set.add(s);
            return set;
        }
        for (int i = 0; i + 2 <= s.length(); i++) {
            set.add(s.substring(i, i + 2));
        }
        return set;
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : s.trim().toLowerCase(Locale.ROOT).toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static final class Index {
        private final List<ChatBiSemMetric> source;
        private final List<ChatBiSemMetric> metrics;
        private final Map<String, ChatBiSemMetric> metricsByCode = new LinkedHashMap<>();
        private final Map<String, Set<String>> exact = new LinkedHashMap<>();
        private final Map<String, Set<String>> valueTerms = new LinkedHashMap<>();
        private final Map<String, Set<String>> tokens = new LinkedHashMap<>();

        private Index(List<ChatBiSemMetric> metrics) {
            this.source = metrics;
            this.metrics = metrics == null ? Collections.emptyList() : new ArrayList<>(metrics);
        }
    }
}
