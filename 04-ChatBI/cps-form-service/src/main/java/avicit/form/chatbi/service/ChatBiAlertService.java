package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiAlertEventDao;
import avicit.form.chatbi.dao.ChatBiAlertRuleDao;
import avicit.form.chatbi.entity.ChatBiAlertEvent;
import avicit.form.chatbi.entity.ChatBiAlertRule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 阈值告警：规则 CRUD + 查询结果触发。
 *
 * <p>触发时机为指标 API 返回结果后；同一规则 10 分钟内只记一次，避免重复问询刷屏。
 * 当前为站内事件，不发送邮件/短信。</p>
 */
@Service
public class ChatBiAlertService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiAlertService.class);
    private static final long COOLDOWN_MS = 10 * 60 * 1000L;

    private final ChatBiAlertRuleDao ruleDao;
    private final ChatBiAlertEventDao eventDao;

    public ChatBiAlertService(ChatBiAlertRuleDao ruleDao, ChatBiAlertEventDao eventDao) {
        this.ruleDao = ruleDao;
        this.eventDao = eventDao;
    }

    public List<ChatBiAlertRule> listRules(String userId) {
        return ruleDao.findByUser(userId);
    }

    public List<ChatBiAlertEvent> recentEvents(String userId, int limit) {
        return eventDao.recent(userId, Math.min(Math.max(limit, 1), 200));
    }

    public ChatBiAlertRule save(ChatBiAlertRule rule, ChatBiUser user) {
        if (rule == null || isBlank(rule.getMetricCode())) {
            throw new IllegalArgumentException("请选择指标");
        }
        if (isBlank(rule.getMetricName())) {
            throw new IllegalArgumentException("指标名不能为空");
        }
        String op = rule.getOperator() == null ? "" : rule.getOperator().trim().toLowerCase(Locale.ROOT);
        if (!op.matches("gt|gte|lt|lte|eq")) {
            throw new IllegalArgumentException("比较符必须是 gt/gte/lt/lte/eq");
        }
        if (rule.getThreshold() == null) {
            throw new IllegalArgumentException("阈值不能为空");
        }
        String enabled = "0".equals(rule.getEnabled()) ? "0" : "1";
        String question = trimToNull(rule.getQuestion());
        if (question != null && question.length() > 500) {
            throw new IllegalArgumentException("问题描述不能超过500字符");
        }

        rule.setOperator(op);
        rule.setEnabled(enabled);
        rule.setQuestion(question);
        rule.setColumnName(trimToNull(rule.getColumnName()));
        rule.setMetricCode(rule.getMetricCode().trim());
        rule.setMetricName(rule.getMetricName().trim());
        rule.setUserId(user == null ? null : user.getUserId());

        if (rule.getId() != null) {
            ChatBiAlertRule exist = ruleDao.findById(rule.getId());
            if (exist == null || !rule.getUserId().equals(exist.getUserId())) {
                throw new IllegalArgumentException("规则不存在或无权访问");
            }
            ruleDao.update(rule);
        } else {
            ruleDao.insert(rule);
        }
        log.info("ChatBI alert rule saved: {} {} {} by {}", rule.getMetricName(),
                rule.getColumnName(), rule.getOperator(), rule.getUserId());
        return rule.getId() == null ? rule : ruleDao.findById(rule.getId());
    }

    public void delete(Long id, ChatBiUser user) {
        if (id == null) {
            throw new IllegalArgumentException("规则ID不能为空");
        }
        if (ruleDao.delete(id, user == null ? null : user.getUserId()) == 0) {
            throw new IllegalArgumentException("规则不存在或无权访问");
        }
    }

    /** 在指标 API 结果上执行当前用户的启用规则，返回触发的消息（每条规则最多一条）。 */
    public List<String> evaluate(String userId, String metricCode, String metricName,
                                 List<String> columns, List<List<Object>> rows, String question) {
        List<String> messages = new ArrayList<>();
        if (isBlank(userId) || isBlank(metricCode) || columns == null || rows == null || rows.isEmpty()) {
            return messages;
        }
        List<ChatBiAlertRule> rules = ruleDao.findEnabled(userId, metricCode);
        long now = System.currentTimeMillis();
        for (ChatBiAlertRule rule : rules) {
            if (rule.getThreshold() == null || !isValidOperator(rule.getOperator())) {
                continue;
            }
            // 可选：只在问题包含指定关键词时检查（如“各车间刚性计划完成率”）
            if (!isBlank(rule.getQuestion())
                    && (question == null || !question.contains(rule.getQuestion()))) {
                continue;
            }
            int idx = columnIndex(rule.getColumnName(), columns, rows);
            if (idx < 0) {
                continue;
            }
            for (List<Object> row : rows) {
                if (row == null || idx >= row.size()) {
                    continue;
                }
                Double value = toDouble(row.get(idx));
                if (value == null || !matches(value, rule.getOperator(), rule.getThreshold())) {
                    continue;
                }
                if (rule.getLastTriggerTime() != null
                        && now - rule.getLastTriggerTime().getTime() < COOLDOWN_MS) {
                    break;
                }
                String dim = firstTextValue(columns, row);
                String msg = "指标「" + (isBlank(metricName) ? rule.getMetricName() : metricName)
                        + "」列「" + columns.get(idx) + "」当前值 " + fmt(value)
                        + " " + opLabel(rule.getOperator()) + " 阈值 " + fmt(rule.getThreshold())
                        + (dim == null ? "" : "（" + dim + "）");
                if (msg.length() > 500) {
                    msg = msg.substring(0, 500);
                }
                ChatBiAlertEvent event = new ChatBiAlertEvent();
                event.setRuleId(rule.getId());
                event.setUserId(userId);
                event.setMetricName(isBlank(metricName) ? rule.getMetricName() : metricName);
                event.setColumnName(columns.get(idx));
                event.setOperator(rule.getOperator());
                event.setThreshold(rule.getThreshold());
                event.setActualValue(value);
                event.setMessage(msg);
                try {
                    eventDao.insert(event);
                    ruleDao.touchTrigger(rule.getId());
                    rule.setLastTriggerTime(new java.util.Date());
                    messages.add(msg);
                } catch (Exception e) {
                    log.warn("ChatBI alert event write failed: {}", e.getMessage());
                }
                break;
            }
        }
        return messages;
    }

    private static int columnIndex(String columnName, List<String> columns, List<List<Object>> rows) {
        if (!isBlank(columnName)) {
            for (int i = 0; i < columns.size(); i++) {
                String c = columns.get(i);
                if (c != null && (c.equalsIgnoreCase(columnName.trim())
                        || c.contains(columnName.trim()) || columnName.trim().contains(c))) {
                    return i;
                }
            }
            return -1;
        }
        // 未指定列：取第一个能解析出数值的列
        for (int i = 0; i < columns.size(); i++) {
            for (List<Object> row : rows) {
                if (row != null && i < row.size() && toDouble(row.get(i)) != null) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static boolean matches(double value, String op, double threshold) {
        switch (op) {
            case "gt": return value > threshold;
            case "gte": return value >= threshold;
            case "lt": return value < threshold;
            case "lte": return value <= threshold;
            case "eq": return Math.abs(value - threshold) < 1e-9;
            default: return false;
        }
    }

    private static boolean isValidOperator(String op) {
        return "gt".equals(op) || "gte".equals(op) || "lt".equals(op)
                || "lte".equals(op) || "eq".equals(op);
    }

    private static String opLabel(String op) {
        switch (op) {
            case "gt": return ">";
            case "gte": return "≥";
            case "lt": return "<";
            case "lte": return "≤";
            case "eq": return "=";
            default: return op;
        }
    }

    private static String firstTextValue(List<String> columns, List<Object> row) {
        int fallback = -1;
        String fallbackValue = null;
        for (int i = 0; i < columns.size() && i < row.size(); i++) {
            Object v = row.get(i);
            if (v instanceof String && toDouble(v) == null) {
                String s = ((String) v).trim();
                if (s.isEmpty()) {
                    continue;
                }
                String c = columns.get(i);
                if (c != null && c.matches(".*(责任人|车间|部门|区域|省份|城市|项目|名称).*")) {
                    return label(c, s);
                }
                if (fallback < 0) {
                    fallback = i;
                    fallbackValue = s;
                }
            }
        }
        return fallback >= 0 ? label(columns.get(fallback), fallbackValue) : null;
    }

    private static String label(String column, String value) {
        String s = value == null ? "" : value;
        if (s.length() > 30) {
            s = s.substring(0, 30) + "…";
        }
        return column + "=" + s;
    }

    private static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) {
            return String.valueOf((long) v);
        }
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static Double toDouble(Object v) {
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            try {
                return Double.parseDouble(((String) v).trim());
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String v = s.trim();
        return v.isEmpty() ? null : v;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
