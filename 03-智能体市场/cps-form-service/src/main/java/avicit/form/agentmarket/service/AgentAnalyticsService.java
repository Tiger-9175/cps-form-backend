package avicit.form.agentmarket.service;

import avicit.form.agentmarket.dao.AgentAnalyticsDao;
import avicit.form.agentmarket.entity.AgentEvent;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用量看板三期分析服务：行为事件、漏斗、留存、日汇总、预测与告警。
 *
 * <p>设计原则：</p>
 * <ul>
 *   <li>事件与日志分工：事件记「用户动作」（漏斗），日志记「调用结果」（质量）；</li>
 *   <li>埋点永不抛错：任何分析写入失败只告警，不影响对话主流程；</li>
 *   <li>汇总可在任意时刻重跑：MERGE 幂等，缺哪天补哪天。</li>
 * </ul>
 *
 * @author agentmarket Team
 * @since 2026-11-04
 */
// ★ 必须与其它 agentmarket 服务同库：缺了 @DS 会落到 primary(default=cps_bd)，
// 而 DG_AGENT_EVENT / DG_AGENT_STAT_DAILY 建在 lcqd 下，运行时会报 ORA-00942。
@Service("agentMarketAnalyticsService")
@DS("lcqd")
public class AgentAnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AgentAnalyticsService.class);

    /** 漏斗固定顺序与展示名（缺数据的步骤补 0，不跳行） */
    private static final String[][] FUNNEL_STEPS = {
            {AgentEvent.TYPE_DETAIL_VIEW, "查看详情"},
            {AgentEvent.TYPE_CHAT_START, "发起对话"},
            {AgentEvent.TYPE_CHAT_DONE, "成功回答"},
            {AgentEvent.TYPE_FAVORITE, "收藏"}
    };

    /** 汇总最大回补天数（防止首次上线一次性扫全表） */
    private static final int MAX_BACKFILL_DAYS = 31;

    private final AgentAnalyticsDao agentAnalyticsDao;

    private final AgentOrgResolver agentOrgResolver;

    public AgentAnalyticsService(
        AgentAnalyticsDao agentAnalyticsDao,
        AgentOrgResolver agentOrgResolver) {
        this.agentAnalyticsDao = agentAnalyticsDao;
        this.agentOrgResolver = agentOrgResolver;
    }

    // ==================== 事件埋点 ====================

    /**
     * 记录一条行为事件（失败只告警）。
     */
    public void record(String eventType, Long agentId, String agentName, String userId, String userName,
                       Long conversationId, Long refId, String extJson) {
        try {
            AgentEvent event = new AgentEvent();
            event.setEventType(eventType);
            event.setAgentId(agentId);
            event.setAgentName(agentName);
            event.setUserId(userId);
            event.setUserName(userName);
            event.setConversationId(conversationId);
            event.setRefId(refId);
            event.setExtJson(extJson == null ? null : (extJson.length() > 1000 ? extJson.substring(0, 1000) : extJson));
            AgentOrgResolver.OrgInfo org = agentOrgResolver.resolve(userId);
            event.setDeptId(org.getDeptId());
            event.setDeptName(org.getDeptName());
            event.setUnitCode(org.getUnitCode());
            agentAnalyticsDao.insertEvent(event);
        } catch (Exception e) {
            log.warn("[agent-market] 事件埋点写入失败：type={}, agentId={}", eventType, agentId, e);
        }
    }

    // ==================== 漏斗 ====================

    /**
     * 漏斗：查看详情 → 发起对话 → 成功回答 → 收藏。
     *
     * <p>同时给出「次数」和「去重人数」：人数更适合衡量真实转化，
     * 次数容易被同一用户反复刷新放大。</p>
     */
    public List<Map<String, Object>> funnel(Map<String, Object> params) {
        Map<String, Map<String, Object>> byType = new HashMap<>();
        List<Map<String, Object>> rows = agentAnalyticsDao.funnel(params);
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                byType.put(String.valueOf(row.get("eventType")), row);
            }
        }
        long base = 0;
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < FUNNEL_STEPS.length; i++) {
            Map<String, Object> row = byType.get(FUNNEL_STEPS[i][0]);
            long total = row == null ? 0 : num(row.get("total"));
            long users = row == null ? 0 : num(row.get("users"));
            if (i == 0) {
                base = users;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("step", FUNNEL_STEPS[i][0]);
            item.put("label", FUNNEL_STEPS[i][1]);
            item.put("total", total);
            item.put("users", users);
            // 转化率按「人数」算，首步 100%
            item.put("rate", base > 0 ? round1(users * 100.0 / base) : 0);
            item.put("dropRate", i > 0 && base > 0 ? round1((base - users) * 100.0 / base) : 0);
            result.add(item);
        }
        return result;
    }

    // ==================== 留存 ====================

    /**
     * 留存（窗口内首日队列）。样本量 < 5 时前端应标注「样本不足」。
     */
    public Map<String, Object> retention(Map<String, Object> params) {
        List<Map<String, Object>> rows = agentAnalyticsDao.retention(params);
        List<Map<String, Object>> cohorts = new ArrayList<>();
        long size = 0;
        long d1 = 0;
        long d7 = 0;
        long d30 = 0;
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                cohorts.add(new LinkedHashMap<>(row));
                size += num(row.get("size"));
                d1 += num(row.get("d1"));
                d7 += num(row.get("d7"));
                d30 += num(row.get("d30"));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cohorts", cohorts);
        result.put("size", size);
        result.put("d1", rate(d1, size));
        result.put("d7", rate(d7, size));
        result.put("d30", rate(d30, size));
        result.put("sampleEnough", size >= 5);
        result.put("note", "口径：窗口内首次活跃日为队列，D1/D7/D30 指第 1/7/30 天是否再次调用");
        return result;
    }

    // ==================== 日汇总 ====================

    /**
     * 补齐日汇总：从「已有汇总的次日」或「今天-30 天」开始，补到昨天。
     *
     * @return 实际补算的天数
     */
    public int rollupIfNeeded() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        String latest = null;
        try {
            latest = agentAnalyticsDao.latestStatDate();
        } catch (Exception e) {
            log.warn("[agent-market] 读取汇总日期失败", e);
            return 0;
        }
        LocalDate from = latest == null ? yesterday.minusDays(MAX_BACKFILL_DAYS - 1L) : LocalDate.parse(latest).plusDays(1);
        if (from.isAfter(yesterday)) {
            return 0;
        }
        return rebuild(from, yesterday);
    }

    /** 按天补算汇总（含首含尾，上限 31 天） */
    public int rebuild(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            return 0;
        }
        long days = to.toEpochDay() - from.toEpochDay() + 1;
        if (days > MAX_BACKFILL_DAYS) {
            from = to.minusDays(MAX_BACKFILL_DAYS - 1L);
        }
        int done = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            try {
                Map<String, Object> params = new HashMap<>();
                params.put("day", d.toString());
                agentAnalyticsDao.mergeDay(params);
                done++;
            } catch (Exception e) {
                log.warn("[agent-market] 日汇总失败：day={}", d, e);
            }
        }
        if (done > 0) {
            log.info("[agent-market] 日汇总完成：{} 天（{} ~ {}）", done, from, to);
        }
        return done;
    }

    /** 日汇总趋势（供长周期与预测） */
    public List<Map<String, Object>> statTrend(Map<String, Object> params) {
        try {
            return agentAnalyticsDao.statTrend(params);
        } catch (Exception e) {
            log.warn("[agent-market] 读取日汇总失败", e);
            return new ArrayList<>();
        }
    }

    // ==================== 预测 ====================

    /**
     * 简单线性回归预测未来 7 天调用量。
     *
     * <p>只取最近 14 个有数据的天做拟合；负值截断为 0。数据量小时仅作趋势参考，
     * 前端需明确标注「预测值」。</p>
     */
    public List<Map<String, Object>> forecast(List<Map<String, Object>> trend, int horizon) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (trend == null || trend.isEmpty()) {
            return result;
        }
        int n = Math.min(14, trend.size());
        int startIdx = trend.size() - n;
        double sumX = 0, sumY = 0, sumXY = 0, sumXX = 0;
        for (int i = 0; i < n; i++) {
            double y = num(trend.get(startIdx + i).get("total"));
            sumX += i;
            sumY += y;
            sumXY += i * y;
            sumXX += i * (double) i;
        }
        double denom = n * sumXX - sumX * sumX;
        double slope = denom == 0 ? 0 : (n * sumXY - sumX * sumY) / denom;
        double intercept = (sumY - slope * sumX) / n;

        LocalDate last = LocalDate.parse(String.valueOf(trend.get(trend.size() - 1).get("date")));
        int h = Math.max(1, Math.min(horizon, 30));
        for (int i = 1; i <= h; i++) {
            double v = Math.max(0, intercept + slope * (n - 1 + i));
            Map<String, Object> item = new LinkedHashMap<>();
            LocalDate d = last.plusDays(i);
            item.put("date", d.toString());
            item.put("day", d.toString().substring(5));
            item.put("value", Math.round(v));
            result.add(item);
        }
        return result;
    }

    // ==================== 告警 ====================

    /**
     * 看板告警：只输出「可执行」的结论，不堆砌指标。
     */
    public List<Map<String, Object>> alerts(List<Map<String, Object>> agents,
                                            List<Map<String, Object>> failCategories,
                                            List<Map<String, Object>> idleAgents) {
        List<Map<String, Object>> alerts = new ArrayList<>();
        if (agents != null) {
            for (Map<String, Object> a : agents) {
                long total = num(a.get("total"));
                double rate = num(a.get("successRate"));
                long p95 = num(a.get("p95CostMs"));
                String name = a.get("agentName") == null ? ("智能体 #" + a.get("agentId")) : String.valueOf(a.get("agentName"));
                if (total >= 5 && rate < 70) {
                    alerts.add(alert("HIGH", "成功率", name,
                            "成功率 " + rate + "%（" + total + " 次调用），建议排查失败原因"));
                }
                if (total >= 3 && p95 >= 15000) {
                    alerts.add(alert("WARN", "响应", name,
                            "P95 " + p95 + "ms，体感偏慢，建议检查模型或工作流耗时"));
                }
            }
        }
        if (failCategories != null) {
            for (Map<String, Object> f : failCategories) {
                String cat = String.valueOf(f.get("category"));
                long count = num(f.get("count"));
                if (count > 0 && ("CONFIG_MISSING".equals(cat) || "NETWORK".equals(cat)
                        || "AUTH".equals(cat) || "NOT_FOUND".equals(cat))) {
                    alerts.add(alert("HIGH", "平台故障", String.valueOf(f.get("label")),
                            "出现 " + count + " 次，属于平台/配置问题，需立即处理"));
                }
            }
        }
        if (idleAgents != null) {
            for (Map<String, Object> idle : idleAgents) {
                alerts.add(alert("WARN", "闲置", String.valueOf(idle.get("agentName")),
                        "统计区间内零调用，确认是否已下线或需要推广"));
            }
        }
        return alerts;
    }

    private Map<String, Object> alert(String level, String type, String target, String message) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("level", level);
        item.put("type", type);
        item.put("target", target);
        item.put("message", message);
        return item;
    }

    /** 闲置智能体（窗口内零调用） */
    public List<Map<String, Object>> idleAgents(Map<String, Object> params) {
        try {
            return agentAnalyticsDao.idleAgents(params);
        } catch (Exception e) {
            log.warn("[agent-market] 闲置智能体查询失败", e);
            return new ArrayList<>();
        }
    }

    // ==================== 工具 ====================

    private long num(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Math.round(Double.parseDouble(String.valueOf(value)));
        } catch (Exception e) {
            return 0L;
        }
    }

    private double rate(long part, long total) {
        return total > 0 ? round1(part * 100.0 / total) : 0;
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
