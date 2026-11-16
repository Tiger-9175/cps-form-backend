package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiMetricCardDao;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 指标语义资产运营：别名、典型问法、负样本、字段、维度值。
 * 写入后立即刷新指标卡片缓存和召回索引。
 */
@Service
public class ChatBiMetricSemanticService {

    private static final List<String> ROLES = Arrays.asList(
            "NAME", "ID", "ORG", "MEASURE", "TIME", "DIMENSION", "OTHER");
    private static final List<String> TYPES = Arrays.asList(
            "STRING", "NUMBER", "DATE", "BOOLEAN");

    private final ChatBiMetricCardDao dao;
    private final ChatBiMetricCardService cards;
    private final ChatBiMetricRecallService recall;

    public ChatBiMetricSemanticService(ChatBiMetricCardDao dao,
                                       ChatBiMetricCardService cards,
                                       ChatBiMetricRecallService recall) {
        this.dao = dao;
        this.cards = cards;
        this.recall = recall;
    }

    public Map<String, Object> assets(String metricCode) {
        requireCode(metricCode);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("metricCode", metricCode);
        data.put("aliases", dao.findAliasesByMetric(metricCode));
        data.put("phrases", dao.findPhrasesByMetric(metricCode));
        data.put("negatives", dao.findNegativesByMetric(metricCode));
        data.put("fields", dao.findFieldsByMetric(metricCode));
        data.put("values", dao.findValuesByMetric(metricCode));
        return data;
    }

    public Map<String, Object> conflicts(String metricCode) {
        requireCode(metricCode);
        List<Map<String, Object>> conflicts = new ArrayList<>();
        for (Map<String, Object> row : dao.findAliasesByMetric(metricCode)) {
            String alias = text(row, "alias");
            if (alias == null) {
                continue;
            }
            int other = dao.countAliasInOtherMetric(alias, metricCode);
            if (other > 0) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("type", "ALIAS");
                item.put("value", alias);
                item.put("otherMetricCount", other);
                item.put("message", "别名已被其他指标使用，跨指标会产生歧义");
                conflicts.add(item);
            }
        }
        return Collections.singletonMap("conflicts", conflicts);
    }

    public void addAlias(String metricCode, String alias, String source, String user) {
        requireCode(metricCode);
        String value = requireText(alias, "别名");
        if (dao.countAliasInOtherMetric(value, metricCode) > 0) {
            throw new IllegalArgumentException("别名已被其他指标使用，不能跨指标重复: " + value);
        }
        try {
            dao.insertAlias(metricCode, value, source == null ? "MANUAL" : source, user);
        } catch (Exception e) {
            throw new IllegalArgumentException("别名已存在或保存失败: " + value);
        }
        refresh();
    }

    public void removeAlias(String metricCode, Long id) {
        requireId(id);
        dao.deleteAlias(id, metricCode);
        refresh();
    }

    public void addPhrase(String metricCode, String question, String intent,
                          String expectedOperator, String user) {
        requireCode(metricCode);
        String value = requireText(question, "典型问法");
        try {
            dao.insertPhrase(metricCode, value, intent, expectedOperator, user);
        } catch (Exception e) {
            throw new IllegalArgumentException("典型问法已存在或保存失败: " + value);
        }
        refresh();
    }

    public void removePhrase(String metricCode, Long id) {
        requireId(id);
        dao.deletePhrase(id, metricCode);
        refresh();
    }

    public void addNegative(String metricCode, String question, String reason, String user) {
        requireCode(metricCode);
        String value = requireText(question, "负样本");
        dao.insertNegative(metricCode, value, reason, user);
        refresh();
    }

    public void removeNegative(String metricCode, Long id) {
        requireId(id);
        dao.deleteNegative(id, metricCode);
        refresh();
    }

    public void saveField(String metricCode, Map<String, String> body, String user) {
        requireCode(metricCode);
        String fieldName = requireText(body.get("fieldName"), "字段名");
        String role = normalizeRole(body.get("role"));
        String fieldType = normalizeType(body.get("fieldType"));
        String nullable = "N".equalsIgnoreCase(body.get("nullable")) ? "N" : "Y";
        Integer sortNo = parseInt(body.get("sortNo"), 0);
        String aliases = trim(body.get("aliases"));
        int updated = dao.updateField(metricCode, fieldName, fieldType, role,
                trim(body.get("unit")), aliases, nullable, sortNo);
        if (updated == 0) {
            dao.insertField(metricCode, fieldName, fieldType, role,
                    trim(body.get("unit")), aliases, nullable, sortNo);
        }
        refresh();
    }

    public void removeField(String metricCode, Long id) {
        requireId(id);
        dao.deleteField(id, metricCode);
        refresh();
    }

    public void addValue(String metricCode, String fieldName, String value, String aliases) {
        requireCode(metricCode);
        String field = requireText(fieldName, "字段名");
        String val = requireText(value, "维度值");
        try {
            dao.insertValue(metricCode, field, val, trim(aliases));
        } catch (Exception e) {
            throw new IllegalArgumentException("维度值已存在或保存失败: " + val);
        }
        refresh();
    }

    public void removeValue(String metricCode, Long id) {
        requireId(id);
        dao.deleteValue(id, metricCode);
        refresh();
    }

    private void refresh() {
        cards.reload();
        recall.refresh();
    }

    private static void requireCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("指标编码不能为空");
        }
    }

    private static void requireId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID不能为空");
        }
    }

    private static String requireText(String text, String label) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException(label + "不能为空");
        }
        return text.trim();
    }

    private static String normalizeRole(String role) {
        String value = role == null ? "DIMENSION" : role.trim().toUpperCase(Locale.ROOT);
        if (!ROLES.contains(value)) {
            throw new IllegalArgumentException("不支持的字段角色: " + role);
        }
        return value;
    }

    private static String normalizeType(String type) {
        String value = type == null ? "STRING" : type.trim().toUpperCase(Locale.ROOT);
        if (!TYPES.contains(value)) {
            throw new IllegalArgumentException("不支持的字段类型: " + type);
        }
        return value;
    }

    private static Integer parseInt(String text, int fallback) {
        try {
            return text == null || text.trim().isEmpty() ? fallback : Integer.parseInt(text.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String trim(String text) {
        return text == null || text.trim().isEmpty() ? null : text.trim();
    }

    private static String text(Map<String, Object> row, String key) {
        if (row == null) {
            return null;
        }
        Object v = row.get(key);
        if (v == null) {
            v = row.get(key.toLowerCase(Locale.ROOT));
        }
        return v == null ? null : String.valueOf(v).trim();
    }
}
