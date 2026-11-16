package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiDialogueStateDao;
import avicit.form.chatbi.dao.ChatBiMetricVersionDao;
import avicit.form.chatbi.entity.ChatBiDialogueState;
import avicit.form.chatbi.entity.ChatBiMetricVersion;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 会话状态与槽位：记录当前指标、时间、筛选、分组。
 * 状态只做上下文增强，不替代现有规则分析器；表未部署时自动降级。
 */
@Service
public class ChatBiDialogueStateService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiDialogueStateService.class);

    private static final Pattern TIME_RANGE = Pattern.compile(
            "(?:近|过去|最近)\\s*\\d+\\s*个?月|(?:本|上|下)月|\\d{1,2}月|"
                    + "(?:本|上|下)季度|\\d{4}年|今年|去年|近\\d+天");

    private final ChatBiDialogueStateDao dao;
    private final ChatBiMetricCardService cards;
    private final ChatBiMetricVersionDao versionDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiDialogueStateService(ChatBiDialogueStateDao dao,
                                      ChatBiMetricCardService cards,
                                      ChatBiMetricVersionDao versionDao) {
        this.dao = dao;
        this.cards = cards;
        this.versionDao = versionDao;
    }

    public ChatBiDialogueState get(String conversationId) {
        if (conversationId == null || conversationId.trim().isEmpty()) {
            return null;
        }
        try {
            return dao.findById(conversationId);
        } catch (Exception e) {
            log.debug("ChatBI dialogue state unavailable: {}", e.getMessage());
            return null;
        }
    }

    public String activeMetricCode(String conversationId) {
        ChatBiDialogueState state = get(conversationId);
        return state == null ? null : state.getActiveMetricCode();
    }

    /**
     * 追问的生效筛选：继承上一轮筛选；如果本轮问题出现同字段的新值，则替换。
     * 例如“黄俊虎有几条任务”后问“那谢鸣超呢”，责任人从黄俊虎替换为谢鸣超。
     */
    public Map<String, String> effectiveParams(String conversationId, String question) {
        return effectiveFilters(conversationId, question);
    }

    public Map<String, String> effectiveFilters(String conversationId, String question) {
        ChatBiDialogueState state = get(conversationId);
        if (state == null) {
            return Collections.emptyMap();
        }
        Map<String, String> filters = readMap(state.getFiltersJson());
        String code = state.getActiveMetricCode();
        if (code != null && question != null) {
            // 本轮明确出现的新值，替换上一轮同字段值；同一问题里的多个值则合并
            Map<String, String> current = new LinkedHashMap<>();
            for (Map.Entry<String, String> e : cards.valueFields(code).entrySet()) {
                if (e.getKey() != null && !e.getKey().trim().isEmpty()
                        && question.contains(e.getKey())) {
                    String old = current.get(e.getValue());
                    if (old == null || !old.contains(e.getKey())) {
                        current.put(e.getValue(), old == null ? e.getKey() : old + "、" + e.getKey());
                    }
                }
            }
            filters.putAll(current);
        }
        return filters;
    }

    /** 指标执行成功后记录状态；同一指标追加条件，新指标重置旧槽位。 */
    public void recordMetric(String conversationId, String question, ChatBiSemMetric metric) {
        if (conversationId == null || metric == null) {
            return;
        }
        ChatBiDialogueState state = get(conversationId);
        boolean same = state != null && metric.getMetricCode() != null
                && metric.getMetricCode().equals(state.getActiveMetricCode());
        if (!same) {
            state = new ChatBiDialogueState();
            state.setConversationId(conversationId);
        }
        Slots slots = extract(question, metric.getMetricCode());
        Map<String, String> filters = same ? readMap(state.getFiltersJson()) : new LinkedHashMap<>();
        filters.putAll(slots.filters);
        List<String> groups = same ? readList(state.getGroupByJson()) : new ArrayList<>();
        for (String g : slots.groupBy) {
            if (!groups.contains(g)) {
                groups.add(g);
            }
        }
        state.setActiveMetricCode(metric.getMetricCode());
        state.setActiveMetricName(metric.getMetricName());
        state.setActiveMetricVersion(currentVersion(metric.getMetricName()));
        if (slots.timeRange != null) {
            state.setTimeRange(slots.timeRange);
        } else if (!same) {
            state.setTimeRange(null);
        }
        state.setFiltersJson(write(filters));
        state.setGroupByJson(write(groups));
        state.setMeasuresJson(null);
        state.setLastIntent(same ? "REFINE" : "NEW_QUERY");
        state.setLastQuestion(question);
        save(state);
    }

    /** 追问成功后更新槽位，保留当前指标。 */
    public void recordFollowUp(String conversationId, String question, String tableId) {
        recordFollowUp(conversationId, question, tableId, null);
    }

    public void recordFollowUp(String conversationId, String question, String tableId,
                               Object result) {
        if (conversationId == null) {
            return;
        }
        ChatBiDialogueState state = get(conversationId);
        if (state == null) {
            state = new ChatBiDialogueState();
            state.setConversationId(conversationId);
        }
        String code = tableId;
        // LLM 宽表或只传空表标识时，沿用当前活跃指标，才能解析本轮新值
        if (code == null || code.startsWith("__LLM_TABLE__")) {
            code = state.getActiveMetricCode();
        }
        Slots slots = extract(question, code);
        Map<String, String> filters = readMap(state.getFiltersJson());
        filters.putAll(slots.filters);
        List<String> groups = readList(state.getGroupByJson());
        for (String g : slots.groupBy) {
            if (!groups.contains(g)) {
                groups.add(g);
            }
        }
        if (code != null) {
            state.setActiveMetricCode(code);
        }
        if (slots.timeRange != null) {
            state.setTimeRange(slots.timeRange);
        }
        state.setFiltersJson(write(filters));
        state.setGroupByJson(write(groups));
        state.setLastIntent(intentOf(result));
        state.setLastQuestion(question);
        save(state);
    }

    /**
     * 上一轮是计数时，省略问法“9月份要完成的”可继承计数意图。
     * 只在没有明确分析动词时补“有多少”，避免覆盖“按…”“列出…”等指令。
     */
    public String inheritQuestion(String conversationId, String question) {
        ChatBiDialogueState state = get(conversationId);
        if (state == null || !"COUNT".equals(state.getLastIntent())
                || question == null || question.trim().isEmpty()) {
            return question;
        }
        if (question.matches(".*(按|统计|列出|明细|筛选|分组|排名|占比|趋势|透视|对比|"
                + "分析|多少|几条|几个|数量|合计|平均|最大|最小).*")) {
            return question;
        }
        return question + " 有多少";
    }

    private String intentOf(Object result) {
        if (!(result instanceof avicit.form.chatbi.dto.ChatBiAskResult)) {
            return "FOLLOW_UP";
        }
        avicit.form.chatbi.dto.ChatBiAskResult r = (avicit.form.chatbi.dto.ChatBiAskResult) result;
        if (r.getRowCount() == 1 && r.getColumns() != null && r.getColumns().size() == 1) {
            String col = r.getColumns().get(0);
            if (col != null && (col.contains("数量") || col.contains("条数")
                    || col.contains("记录数") || col.contains("人数"))) {
                return "COUNT";
            }
        }
        return "FOLLOW_UP";
    }

    public void recordPlan(String conversationId, avicit.form.dataqa.engine.QueryPlan plan) {
        if (conversationId == null || plan == null) {
            return;
        }
        ChatBiDialogueState state = get(conversationId);
        if (state == null) {
            return;
        }
        state.setLastPlanJson(write(plan));
        save(state);
    }

    /** 找到当前指标最新已审批版本，写入会话快照。 */
    private String currentVersion(String metricName) {
        if (metricName == null || versionDao == null) {
            return null;
        }
        try {
            List<ChatBiMetricVersion> versions = versionDao.findByMetricName(metricName);
            String latest = null;
            for (ChatBiMetricVersion v : versions) {
                if (v == null || !"APPROVED".equalsIgnoreCase(v.getStatus())
                        || v.getVersionNo() == null) {
                    continue;
                }
                if (latest == null || v.getVersionNo() > Integer.parseInt(latest)) {
                    latest = String.valueOf(v.getVersionNo());
                }
            }
            return latest;
        } catch (Exception e) {
            log.debug("ChatBI metric version lookup skipped: {}", e.getMessage());
            return null;
        }
    }

    public void clear(String conversationId) {
        try {
            dao.delete(conversationId);
        } catch (Exception e) {
            log.debug("ChatBI dialogue state clear skipped: {}", e.getMessage());
        }
    }

    private void save(ChatBiDialogueState state) {
        try {
            dao.upsert(state);
        } catch (Exception e) {
            log.debug("ChatBI dialogue state save skipped: {}", e.getMessage());
        }
    }

    private Slots extract(String question, String metricCode) {
        Slots slots = new Slots();
        String q = question == null ? "" : question;
        Matcher m = TIME_RANGE.matcher(q);
        if (m.find()) {
            slots.timeRange = m.group();
        }
        if (metricCode == null) {
            return slots;
        }
        for (Map.Entry<String, String> e : cards.valueFields(metricCode).entrySet()) {
            if (e.getKey() == null || e.getKey().trim().isEmpty()) {
                continue;
            }
            if (q.contains(e.getKey())) {
                String old = slots.filters.get(e.getValue());
                if (old == null || !old.contains(e.getKey())) {
                    slots.filters.put(e.getValue(),
                            old == null ? e.getKey() : old + "、" + e.getKey());
                }
            }
        }
        for (Map.Entry<String, String> e : cards.fieldNames(metricCode).entrySet()) {
            String term = e.getKey();
            if (term != null && (q.contains("按" + term) || q.contains("各" + term)
                    || q.contains("分" + term) || q.contains("按" + e.getValue()))) {
                if (!slots.groupBy.contains(e.getValue())) {
                    slots.groupBy.add(e.getValue());
                }
            }
        }
        return slots;
    }

    private String write(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, String> readMap(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<LinkedHashMap<String, String>>() { });
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private List<String> readList(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<ArrayList<String>>() { });
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static final class Slots {
        private String timeRange;
        private final Map<String, String> filters = new LinkedHashMap<>();
        private final List<String> groupBy = new ArrayList<>();
    }
}
