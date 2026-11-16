package avicit.form.datagovernance.common;

import java.util.regex.Pattern;

/**
 * SQL 标识符安全校验工具。
 *
 * <p>用于校验动态 SQL 中拼接的表名、字段名、Schema 名等标识符，
 * 防止 SQL 注入攻击。仅允许合法的 Oracle 标识符字符：
 * 字母、数字、下划线(_)、美元符($)、井号(#)。</p>
 *
 * <p>使用示例：
 * <pre>
 *   SqlIdentifierValidator.validate("MY_TABLE");   // 通过
 *   SqlIdentifierValidator.validate("DROP TABLE");  // 抛出异常
 * </pre></p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
public final class SqlIdentifierValidator {

    /** Oracle 合法标识符正则：字母开头，后跟字母/数字/下划线/美元符/井号，最大128字符 */
    private static final Pattern VALID_IDENTIFIER = Pattern.compile(
            "^[A-Za-z][A-Za-z0-9_$#]{0,127}$");

    /** SQL 注入关键字黑名单（不区分大小写） */
    private static final Pattern INJECTION_PATTERN = Pattern.compile(
            "(?i)\\b(SELECT|INSERT|UPDATE|DELETE|DROP|CREATE|ALTER|TRUNCATE|MERGE|"
            + "EXEC|EXECUTE|UNION|GRANT|REVOKE|DECLARE|BEGIN|COMMIT|ROLLBACK|"
            + "WHERE|FROM|JOIN|INTO|VALUES|SET|HAVING|ORDER|GROUP)\\b");

    private SqlIdentifierValidator() {
        // 工具类，禁止实例化
    }

    /**
     * 校验单个 SQL 标识符是否安全。
     *
     * @param identifier 标识符名称
     * @throws DataGovernanceException 如果标识符不合法
     */
    public static void validate(String identifier) {
        if (identifier == null || identifier.trim().isEmpty()) {
            throw new DataGovernanceException("SQL 标识符不能为空");
        }
        String trimmed = identifier.trim();
        if (!VALID_IDENTIFIER.matcher(trimmed).matches()) {
            throw new DataGovernanceException("非法的 SQL 标识符: " + trimmed);
        }
        if (INJECTION_PATTERN.matcher(trimmed).find()) {
            throw new DataGovernanceException("SQL 标识符包含注入风险关键字: " + trimmed);
        }
    }

    /**
     * 批量校验多个 SQL 标识符。
     *
     * @param identifiers 标识符数组
     * @throws DataGovernanceException 如果任一标识符不合法
     */
    public static void validateAll(String... identifiers) {
        if (identifiers != null) {
            for (String id : identifiers) {
                validate(id);
            }
        }
    }

    /**
     * 校验带 Schema 前缀的表名（如 "SCHEMA.TABLE"）。
     * 会分别校验 Schema 和表名部分。
     *
     * @param schema     Schema 名称
     * @param tableName  表名
     * @param columnName 字段名（可为 null）
     * @throws DataGovernanceException 如果任一标识符不合法
     */
    public static void validateTableColumn(String schema, String tableName, String columnName) {
        validate(schema);
        validate(tableName);
        if (columnName != null && !columnName.isEmpty()) {
            validate(columnName);
        }
    }
}
