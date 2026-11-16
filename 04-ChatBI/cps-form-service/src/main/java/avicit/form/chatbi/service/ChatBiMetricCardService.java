package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiMetricCardDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 指标卡片运行时缓存：别名、典型问法、字段、维度值。
 * 表未部署时返回空集合，不影响既有路由。
 */
@Service
public class ChatBiMetricCardService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiMetricCardService.class);

    private final ChatBiMetricCardDao dao;
    private volatile Map<String, List<String>> aliases = Collections.emptyMap();
    private volatile Map<String, List<String>> phrases = Collections.emptyMap();
    private volatile Map<String, List<String>> fieldTerms = Collections.emptyMap();
    private volatile Map<String, List<String>> values = Collections.emptyMap();
    private volatile Map<String, List<String>> negatives = Collections.emptyMap();
    /** 指标 -> 字段术语（字段名/别名） -> 规范字段名 */
    private volatile Map<String, Map<String, String>> fieldNames = Collections.emptyMap();
    /** 指标 -> 维度值（值/别名） -> 规范字段名 */
    private volatile Map<String, Map<String, String>> valueFields = Collections.emptyMap();

    public ChatBiMetricCardService(ChatBiMetricCardDao dao) {
        this.dao = dao;
    }

    @PostConstruct
    public synchronized void reload() {
        try {
            Map<String, List<String>> a = new LinkedHashMap<>();
            for (Map<String, Object> row : safe(dao.findAliases())) {
                add(a, text(row, "metricCode"), text(row, "alias"));
            }
            Map<String, List<String>> p = new LinkedHashMap<>();
            for (Map<String, Object> row : safe(dao.findPhrases())) {
                add(p, text(row, "metricCode"), text(row, "question"));
            }
            Map<String, List<String>> n = new LinkedHashMap<>();
            for (Map<String, Object> row : safe(dao.findNegatives())) {
                add(n, text(row, "metricCode"), text(row, "question"));
            }
            Map<String, List<String>> f = new LinkedHashMap<>();
            Map<String, Map<String, String>> fn = new LinkedHashMap<>();
            for (Map<String, Object> row : safe(dao.findFields())) {
                String code = text(row, "metricCode");
                String field = text(row, "fieldName");
                add(f, code, field);
                putField(fn, code, field, field);
                for (String alias : split(text(row, "aliases"))) {
                    add(f, code, alias);
                    putField(fn, code, alias, field);
                }
            }
            Map<String, List<String>> v = new LinkedHashMap<>();
            Map<String, Map<String, String>> vf = new LinkedHashMap<>();
            for (Map<String, Object> row : safe(dao.findValues())) {
                String code = text(row, "metricCode");
                String field = text(row, "fieldName");
                String value = text(row, "value");
                add(v, code, value);
                putField(vf, code, value, field);
                for (String alias : split(text(row, "aliases"))) {
                    add(v, code, alias);
                    putField(vf, code, alias, field);
                }
            }
            this.aliases = freeze(a);
            this.phrases = freeze(p);
            this.fieldTerms = freeze(f);
            this.values = freeze(v);
            this.negatives = freeze(n);
            this.fieldNames = freezeNested(fn);
            this.valueFields = freezeNested(vf);
            log.info("ChatBI metric cards loaded: {} aliases metric(s), {} phrases metric(s), {} field metric(s), {} value metric(s)",
                    aliases.size(), phrases.size(), fieldTerms.size(), values.size());
        } catch (Exception e) {
            // 语义表未部署/权限不足时降级为空，不影响旧链路
            log.warn("ChatBI metric card load skipped: {}", e.getMessage());
        }
    }

    public List<String> aliases(String metricCode) {
        return get(aliases, metricCode);
    }

    public List<String> phrases(String metricCode) {
        return get(phrases, metricCode);
    }

    public List<String> fieldTerms(String metricCode) {
        return get(fieldTerms, metricCode);
    }

    public List<String> values(String metricCode) {
        return get(values, metricCode);
    }

    public List<String> negatives(String metricCode) {
        return get(negatives, metricCode);
    }

    public Map<String, String> valueFields(String metricCode) {
        if (metricCode == null) {
            return Collections.emptyMap();
        }
        Map<String, String> map = valueFields.get(metricCode);
        return map == null ? Collections.emptyMap() : map;
    }

    public String canonicalField(String metricCode, String term) {
        if (metricCode == null || term == null) {
            return null;
        }
        Map<String, String> map = fieldNames.get(metricCode);
        return map == null ? null : map.get(term);
    }

    public Map<String, String> fieldNames(String metricCode) {
        if (metricCode == null) {
            return Collections.emptyMap();
        }
        Map<String, String> map = fieldNames.get(metricCode);
        return map == null ? Collections.emptyMap() : map;
    }

    public boolean hasCard(String metricCode) {
        return !aliases(metricCode).isEmpty() || !phrases(metricCode).isEmpty()
                || !fieldTerms(metricCode).isEmpty();
    }

    private static List<String> get(Map<String, List<String>> map, String code) {
        if (code == null) {
            return Collections.emptyList();
        }
        List<String> list = map.get(code);
        return list == null ? Collections.emptyList() : list;
    }

    private static void add(Map<String, List<String>> map, String code, String value) {
        if (code == null || value == null || value.trim().isEmpty()) {
            return;
        }
        map.computeIfAbsent(code, k -> new ArrayList<>()).add(value.trim());
    }

    private static Map<String, List<String>> freeze(Map<String, List<String>> source) {
        Map<String, List<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : source.entrySet()) {
            copy.put(e.getKey(), Collections.unmodifiableList(
                    new ArrayList<>(new LinkedHashSet<>(e.getValue()))));
        }
        return Collections.unmodifiableMap(copy);
    }

    private static void putField(Map<String, Map<String, String>> map, String code, String term, String field) {
        if (code == null || term == null || field == null) {
            return;
        }
        map.computeIfAbsent(code, k -> new LinkedHashMap<>()).put(term, field);
    }

    private static Map<String, Map<String, String>> freezeNested(Map<String, Map<String, String>> source) {
        Map<String, Map<String, String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, String>> e : source.entrySet()) {
            copy.put(e.getKey(), Collections.unmodifiableMap(new LinkedHashMap<>(e.getValue())));
        }
        return Collections.unmodifiableMap(copy);
    }

    private static List<Map<String, Object>> safe(List<Map<String, Object>> list) {
        return list == null ? Collections.emptyList() : list;
    }

    private static String text(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        Object v = row.get(key);
        if (v == null) {
            v = row.get(key.toLowerCase(Locale.ROOT));
        }
        if (v == null) {
            for (Map.Entry<String, Object> e : row.entrySet()) {
                if (key.equalsIgnoreCase(e.getKey())) {
                    v = e.getValue();
                    break;
                }
            }
        }
        return v == null ? null : String.valueOf(v).trim();
    }

    private static List<String> split(String text) {
        List<String> list = new ArrayList<>();
        if (text == null) {
            return list;
        }
        for (String part : text.split("[,，、|;；]")) {
            if (!part.trim().isEmpty()) {
                list.add(part.trim());
            }
        }
        return list;
    }
}
