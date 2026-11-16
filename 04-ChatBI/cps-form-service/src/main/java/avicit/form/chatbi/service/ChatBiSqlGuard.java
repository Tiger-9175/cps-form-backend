package avicit.form.chatbi.service;

import java.util.regex.Pattern;

/**
 * SQL 模板安全校验：只允许单条 SELECT/WITH，禁止注释、多语句和 DML/DDL。
 * 这是“模板/视图”通道的底线；真正权限仍应由只读数据库账号兜底。
 */
public final class ChatBiSqlGuard {

    private static final Pattern FORBIDDEN = Pattern.compile(
            "(?i)\\b(insert|update|delete|merge|drop|alter|truncate|create|grant|revoke|"
                    + "begin|call|execute|commit|rollback)\\b");
    private static final int MAX_LENGTH = 1000;

    private ChatBiSqlGuard() {
    }

    public static String validate(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new IllegalArgumentException("SQL 模板不能为空");
        }
        String s = sql.trim();
        if (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        if (s.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("SQL 模板不能超过 " + MAX_LENGTH + " 字符");
        }
        if (s.contains(";")) {
            throw new IllegalArgumentException("SQL 模板只允许单条语句，不能包含分号");
        }
        if (s.contains("--") || s.contains("/*") || s.contains("*/")) {
            throw new IllegalArgumentException("SQL 模板不允许注释");
        }
        String lower = s.toLowerCase();
        if (!lower.startsWith("select") && !lower.startsWith("with")) {
            throw new IllegalArgumentException("SQL 模板必须以 SELECT 或 WITH 开头");
        }
        if (FORBIDDEN.matcher(s).find()) {
            throw new IllegalArgumentException("SQL 模板包含禁止的写操作关键字");
        }
        return s;
    }
}
