package avicit.form.chatbinext.config;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
@DS("lcqd")
public class ChatBiNextAuditService {

    private final JdbcTemplate jdbcTemplate;

    public ChatBiNextAuditService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 字段级变更：before/after 为同一对象的字段 Map。 */
    public void recordFieldChanges(String userId, String action, String targetType,
                                   String targetId, Map<String, Object> before,
                                   Map<String, Object> after) {
        if (userId == null) {
            userId = "unknown";
        }
        java.util.Set<String> keys = new java.util.LinkedHashSet<>();
        if (before != null) {
            keys.addAll(before.keySet());
        }
        if (after != null) {
            keys.addAll(after.keySet());
        }
        for (String key : keys) {
            Object oldValue = before == null ? null : before.get(key);
            Object newValue = after == null ? null : after.get(key);
            String oldText = value(oldValue);
            String newText = value(newValue);
            if (oldText.equals(newText)) {
                continue;
            }
            try {
                jdbcTemplate.update(
                        "INSERT INTO LCQD.CHATBI_NEXT_AUDIT_FIELD "
                                + "(ID, USER_ID, ACTION, TARGET_TYPE, TARGET_ID, FIELD_NAME, "
                                + "OLD_VALUE, NEW_VALUE, CREATED_AT) VALUES (?, ?, ?, ?, ?, ?, ?, ?, SYSDATE)",
                        "field-" + UUID.randomUUID().toString().replace("-", ""),
                        userId, action, targetType, targetId, key,
                        truncate(oldText), truncate(newText));
            } catch (Exception ignored) {
                // 审计失败不影响主流程
            }
        }
    }

    private static String value(Object value) {
        if (value == null) {
            return "";
        }
        return String.valueOf(value);
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > 4000 ? value.substring(0, 4000) : value;
    }

    public java.util.List<Map<String, Object>> fields(int limit) {
        int size = Math.max(1, Math.min(limit, 500));
        return jdbcTemplate.queryForList(
                "SELECT * FROM (SELECT ID, USER_ID, ACTION, TARGET_TYPE, TARGET_ID, FIELD_NAME, "
                        + "DBMS_LOB.SUBSTR(OLD_VALUE, 2000, 1) AS OLD_VALUE, "
                        + "DBMS_LOB.SUBSTR(NEW_VALUE, 2000, 1) AS NEW_VALUE, "
                        + "TO_CHAR(CREATED_AT, 'YYYY-MM-DD HH24:MI:SS') AS CREATED_AT "
                        + "FROM LCQD.CHATBI_NEXT_AUDIT_FIELD ORDER BY CREATED_AT DESC) "
                        + "WHERE ROWNUM <= ?", size);
    }

    public void record(String userId, String method, String path, int status, String query) {
        try {
            jdbcTemplate.update(
                    "INSERT INTO LCQD.CHATBI_NEXT_AUDIT_LOG "
                            + "(ID, USER_ID, METHOD, PATH, STATUS, DETAIL, CREATED_AT) "
                            + "VALUES (?, ?, ?, ?, ?, ?, SYSDATE)",
                    "audit-" + UUID.randomUUID().toString().replace("-", ""),
                    userId, method, path, status, query);
        } catch (Exception ignored) {
            // 审计失败不能影响主请求
        }
    }
}
