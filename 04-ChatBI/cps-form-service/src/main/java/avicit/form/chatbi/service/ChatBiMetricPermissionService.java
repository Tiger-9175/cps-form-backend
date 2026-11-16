package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiPermissionContext;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiMetricPermissionDao;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 指标级权限：无规则=兼容历史默认允许；有规则时 DENY 优先、ALLOW 必须命中。
 */
@Service
public class ChatBiMetricPermissionService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiMetricPermissionService.class);

    private final ChatBiMetricPermissionDao dao;
    private volatile Map<String, List<Rule>> rules = Collections.emptyMap();

    public ChatBiMetricPermissionService(ChatBiMetricPermissionDao dao) {
        this.dao = dao;
    }

    @PostConstruct
    public synchronized void reload() {
        try {
            Map<String, List<Rule>> map = new LinkedHashMap<>();
            for (Map<String, Object> row : safe(dao.findAll())) {
                String code = text(row, "metricCode");
                String type = text(row, "subjectType");
                String subject = text(row, "subjectId");
                String effect = text(row, "effect");
                if (code == null || subject == null) {
                    continue;
                }
                map.computeIfAbsent(code, k -> new ArrayList<>())
                        .add(new Rule(type, subject, effect));
            }
            this.rules = Collections.unmodifiableMap(map);
            log.info("ChatBI metric permissions loaded: {} metric(s)", rules.size());
        } catch (Exception e) {
            // 权限表未部署/查询失败时兼容历史，不阻断问数
            log.warn("ChatBI metric permission load skipped: {}", e.getMessage());
        }
    }

    public boolean isAllowed(String metricCode) {
        if (metricCode == null || metricCode.trim().isEmpty()) {
            return true;
        }
        List<Rule> list = rules.get(metricCode);
        if (list == null || list.isEmpty()) {
            return true;
        }
        ChatBiUser user = ChatBiPermissionContext.get();
        if (user == null || user.getUserId() == null) {
            return false;
        }
        boolean allow = false;
        for (Rule r : list) {
            if (!r.matches(user)) {
                continue;
            }
            if ("DENY".equalsIgnoreCase(r.effect)) {
                return false;
            }
            if ("ALLOW".equalsIgnoreCase(r.effect)) {
                allow = true;
            }
        }
        return allow;
    }

    public List<ChatBiSemMetric> filterAllowed(List<ChatBiSemMetric> metrics) {
        if (metrics == null || metrics.isEmpty()) {
            return Collections.emptyList();
        }
        List<ChatBiSemMetric> out = new ArrayList<>();
        for (ChatBiSemMetric m : metrics) {
            if (m != null && isAllowed(m.getMetricCode())) {
                out.add(m);
            }
        }
        return out;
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

    private static final class Rule {
        private final String type;
        private final String subject;
        private final String effect;

        private Rule(String type, String subject, String effect) {
            this.type = type == null ? "" : type.toUpperCase(Locale.ROOT);
            this.subject = subject;
            this.effect = effect == null ? "ALLOW" : effect.toUpperCase(Locale.ROOT);
        }

        private boolean matches(ChatBiUser user) {
            if ("ALL".equals(type)) {
                return true;
            }
            if ("USER".equals(type)) {
                return subject.equalsIgnoreCase(user.getUserId());
            }
            if ("DEPT".equals(type)) {
                return user.getDeptId() != null && subject.equalsIgnoreCase(user.getDeptId());
            }
            return false;
        }
    }
}
