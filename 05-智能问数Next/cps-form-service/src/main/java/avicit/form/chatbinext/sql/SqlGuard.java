package avicit.form.chatbinext.sql;

import avicit.form.chatbinext.dto.GuardResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 新平台 SQL 底线校验：只读、单语句、表白名单。 */
@Component("chatBiNextSqlGuard")
public class SqlGuard {

    private static final Pattern TABLE_REF = Pattern.compile(
            "(?i)\\b(?:from|join)\\s+([a-z0-9_$.]+)");
    private static final Pattern FORBIDDEN = Pattern.compile(
            "(?i)\\b(insert|update|delete|merge|drop|alter|truncate|create|grant|revoke|"
                    + "begin|call|execute|commit|rollback)\\b");

    public GuardResult validate(String sql, Set<String> allowedTables) {
        GuardResult result = new GuardResult();
        List<String> errors = new ArrayList<>();
        if (sql == null || sql.trim().isEmpty()) {
            errors.add("SQL 不能为空");
            result.setValid(false);
            result.setErrors(errors);
            return result;
        }
        String normalized = sql.trim();
        if (normalized.endsWith(";")) {
            normalized = normalized.substring(0, normalized.length() - 1).trim();
        }
        if (normalized.contains(";")) {
            errors.add("不允许多条 SQL");
        }
        if (normalized.contains("--") || normalized.contains("/*")) {
            errors.add("不允许 SQL 注释");
        }
        String upper = normalized.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("SELECT") && !upper.startsWith("WITH")) {
            errors.add("只允许 SELECT / WITH");
        }
        if (FORBIDDEN.matcher(normalized).find()) {
            errors.add("包含禁止的写操作关键字");
        }
        List<String> tables = new ArrayList<>();
        Matcher matcher = TABLE_REF.matcher(normalized);
        while (matcher.find()) {
            String table = normalizeTable(matcher.group(1));
            if (!tables.contains(table)) {
                tables.add(table);
            }
            if (allowedTables != null && !allowedTables.contains(table)) {
                errors.add("表不在语义模型白名单: " + table);
            }
        }
        if (tables.isEmpty()) {
            errors.add("未识别到 FROM/JOIN 表");
        }
        result.setValid(errors.isEmpty());
        result.setErrors(errors);
        result.setTables(tables);
        result.setSql(normalized);
        return result;
    }

    private static String normalizeTable(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1);
        }
        int dot = value.lastIndexOf('.');
        if (dot >= 0) {
            value = value.substring(dot + 1);
        }
        return value.replace("\"", "").toUpperCase(Locale.ROOT);
    }
}
