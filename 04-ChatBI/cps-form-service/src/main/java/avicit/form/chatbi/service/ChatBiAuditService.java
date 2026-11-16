package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.common.PageResult;
import avicit.form.chatbi.dao.ChatBiQueryLogDao;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.entity.ChatBiQueryLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 问答审计：成功/失败均落库；写入失败不影响主链路。 */
@Service
public class ChatBiAuditService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiAuditService.class);

    private final ChatBiQueryLogDao logDao;

    public ChatBiAuditService(ChatBiQueryLogDao logDao) {
        this.logDao = logDao;
    }

    public void log(String question, String sessionId, ChatBiAskResult result, ChatBiUser user) {
        try {
            ChatBiQueryLog entry = new ChatBiQueryLog();
            entry.setSessionId(truncate(sessionId, 64));
            entry.setQuestion(truncate(question, 1000));
            entry.setSqlText(truncate(result.getFinalSql() != null ? result.getFinalSql() : result.getSql(), 4000));
            entry.setDurationMs(result.getElapsedMs() > 0 ? result.getElapsedMs() : null);
            entry.setStatus(result.isSuccess() ? "SUCCESS" : "FAILED");
            entry.setErrorMsg(truncate(result.getError(), 2000));
            entry.setEngineMode(truncate(result.getMode(), 20));
            entry.setChartType(truncate(result.getChartType(), 20));
            entry.setRowCount(result.isSuccess() ? result.getRowCount() : null);
            if (user != null) {
                entry.setUserId(truncate(user.getUserId(), 64));
                entry.setUserName(truncate(user.getUserName(), 100));
                entry.setDeptId(truncate(user.getDeptId(), 64));
                entry.setClientIp(truncate(user.getClientIp(), 64));
            }
            entry.setHitMode(truncate(result.getHitMode(), 20));
            entry.setCandidateScore(result.getCandidateScore());
            entry.setSessionTurn(result.getSessionTurn());
            logDao.insert(entry);
        } catch (Exception e) {
            log.warn("ChatBI audit log write failed: {}", e.getMessage());
        }
    }

    public PageResult<ChatBiQueryLog> page(int pageNum, int pageSize, String status, String keyword) {
        return page(pageNum, pageSize, status, keyword, null, null, null, null);
    }

    public PageResult<ChatBiQueryLog> page(int pageNum, int pageSize, String status, String keyword,
                                           String userId, String deptId, String startTime, String endTime) {
        int p = Math.max(pageNum, 1);
        int s = Math.min(Math.max(pageSize, 1), 200);
        String st = emptyToNull(status);
        String kw = emptyToNull(keyword);
        String uid = emptyToNull(userId);
        String did = emptyToNull(deptId);
        String start = emptyToNull(startTime);
        String end = emptyToNull(endTime);
        int total = logDao.countPage(st, kw, uid, did, start, end);
        List<ChatBiQueryLog> rows = logDao.findPage(st, kw, uid, did, start, end, (p - 1) * s, s);
        return PageResult.of(rows, total, p, s);
    }

    public Map<String, Object> stats() {
        Map<String, Object> today = logDao.statsToday();
        long total = toLong(today == null ? null : today.get("todayCount"));
        long success = toLong(today == null ? null : today.get("todaySuccess"));
        double avg = toDouble(today == null ? null : today.get("avgDurationMs"));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("todayCount", total);
        payload.put("todaySuccess", success);
        payload.put("successRate", total == 0 ? 0 : Math.round(success * 1000.0 / total) / 10.0);
        payload.put("todayFailed", total - success);
        payload.put("avgDurationMs", (long) avg);
        Long p95 = logDao.p95Today();
        payload.put("p95DurationMs", p95 == null ? 0L : p95);
        payload.put("trend", logDao.trend7d());
        return payload;
    }

    private static String emptyToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static long toLong(Object v) {
        return v instanceof Number ? ((Number) v).longValue() : 0L;
    }

    private static double toDouble(Object v) {
        return v instanceof Number ? ((Number) v).doubleValue() : 0D;
    }
}
