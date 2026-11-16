package avicit.form.resultshare.common;

import avicit.form.resultshare.dto.FieldTypeEnum;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 数据同步「源 SQL」安全守卫。
 *
 * <p>管理员手写的源 SQL 只会被平台<b>包装成内联视图</b>使用（{@code SELECT * FROM ( 源SQL ) RS_SRC}），
 * 因此本类只做三件事：</p>
 * <ol>
 *   <li><b>归一化</b>：去首尾空白、去末尾分号；</li>
 *   <li><b>单语句 + 只读校验</b>：剥离注释与字符串字面量后，不允许出现分号，且必须以
 *       {@code SELECT} / {@code WITH} 开头，不允许 DML/DDL/DCL/事务/存储过程关键字；</li>
 *   <li><b>包装</b>：生成探查 SQL、预览 SQL 与内联视图片段。</li>
 * </ol>
 *
 * <p>注意：本校验是"防误写"而非"防恶意"——配置入口仅管理员可用，
 * 真正的注入面在拼接列名时，由调用方对列名走 {@link #quoteIdentifier(String)} 白名单。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
public final class ResultSyncSqlGuard {

    /** 内联视图别名（固定，避免与源 SQL 内部别名冲突时可读性下降） */
    public static final String SOURCE_ALIAS = "RS_SRC";

    /** 源 SQL 最大长度（字符） */
    private static final int MAX_SQL_LENGTH = 8000;

    /** 合法列名/标识符：字母开头，后跟字母数字下划线美元符井号 */
    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z][A-Za-z0-9_$#]{0,127}$");

    /** 禁止出现的关键字（DML/DDL/DCL/事务/过程/系统包） */
    private static final Pattern FORBIDDEN = Pattern.compile(
            "(?i)\\b(INSERT|UPDATE|DELETE|MERGE|DROP|ALTER|TRUNCATE|CREATE|GRANT|REVOKE|"
            + "BEGIN|DECLARE|COMMIT|ROLLBACK|SAVEPOINT|CALL|EXEC|EXECUTE|"
            + "ANALYZE|AUDIT|NOAUDIT|LOCK|PURGE|RENAME|FLASHBACK|"
            + "DBMS_\\w+|UTL_\\w+)\\b");

    private ResultSyncSqlGuard() {
        // 工具类，禁止实例化
    }

    /**
     * 校验并归一化源 SQL。
     *
     * @param raw 原始 SQL
     * @return 去掉首尾空白与末尾分号的 SQL
     * @throws ResultShareException 为空 / 超长 / 多语句 / 非查询语句 / 含禁止关键字
     */
    public static String normalize(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ResultShareException("源 SQL 不能为空");
        }
        String sql = raw.trim();
        while (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).trim();
        }
        if (sql.isEmpty()) {
            throw new ResultShareException("源 SQL 不能为空");
        }
        if (sql.length() > MAX_SQL_LENGTH) {
            throw new ResultShareException("源 SQL 过长（上限 " + MAX_SQL_LENGTH + " 字符）");
        }

        String skeleton = skeleton(sql);
        if (skeleton.contains(";")) {
            throw new ResultShareException("源 SQL 只允许单条语句（不能包含分号）");
        }
        String upper = skeleton.trim().toUpperCase();
        if (!upper.startsWith("SELECT") && !upper.startsWith("WITH")) {
            throw new ResultShareException("源 SQL 只允许 SELECT 查询语句");
        }
        Matcher m = FORBIDDEN.matcher(skeleton);
        if (m.find()) {
            throw new ResultShareException("源 SQL 含不允许的关键字: " + m.group(1).toUpperCase());
        }
        return sql;
    }

    /**
     * 剥离注释与单引号字符串字面量后的"骨架"，用于关键字与分号扫描。
     *
     * @param sql 源 SQL
     * @return 骨架文本
     */
    private static String skeleton(String sql) {
        String s = sql;
        s = s.replaceAll("--[^\\r\\n]*", " ");
        s = s.replaceAll("(?s)/\\*.*?\\*/", " ");
        s = s.replaceAll("'(?:[^']|'')*'", "''");
        return s;
    }

    /**
     * 生成内联视图片段：{@code ( 源SQL ) RS_SRC}。
     *
     * @param normalizedSql 已归一化的源 SQL
     * @return 内联视图片段
     */
    public static String asInlineView(String normalizedSql) {
        return "( " + normalizedSql + " ) " + SOURCE_ALIAS;
    }

    /**
     * 生成「解析列」SQL：不取数据，只取元数据。
     *
     * @param normalizedSql 已归一化的源 SQL
     * @return 探查 SQL
     */
    public static String probeSql(String normalizedSql) {
        return "SELECT * FROM ( " + normalizedSql + " ) " + SOURCE_ALIAS + " WHERE 1 = 0";
    }

    /**
     * 生成「试运行」SQL：取前 N 行。
     *
     * <p>用 {@code FETCH FIRST} 而非 {@code ROWNUM} 包装，避免源 SQL 自带 {@code ROWNUM}
     * 时行数限制被绕过。</p>
     *
     * @param normalizedSql 已归一化的源 SQL
     * @param limit         行数（调用方已做上限收敛）
     * @return 预览 SQL
     */
    public static String previewSql(String normalizedSql, int limit) {
        return "SELECT * FROM ( " + normalizedSql + " ) " + SOURCE_ALIAS
                + " FETCH FIRST " + limit + " ROWS ONLY";
    }

    /**
     * 校验并引用一个列名（{@code COL_A} → {@code "COL_A"}）。
     *
     * <p>列名来源必须是「列解析结果集」或「字段定义」，绝不接收前端任意字符串直接拼接。</p>
     *
     * @param name 列名
     * @return 带双引号的标识符
     * @throws ResultShareException 列名为空或含非法字符
     */
    public static String quoteIdentifier(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new ResultShareException("列名不能为空");
        }
        String n = name.trim();
        if (n.length() > 1 && n.startsWith("\"") && n.endsWith("\"")) {
            n = n.substring(1, n.length() - 1);
        }
        if (!IDENTIFIER.matcher(n).matches()) {
            throw new ResultShareException("非法的列名: " + name);
        }
        // ★ 保持大小写：未加引号建的列在结果集中已是大写；若源列本身是带引号的大小写混合标识符，
        //   大写化会导致 ORA-00904，故此处只加引号、不改变内容。
        return "\"" + n + "\"";
    }

    /**
     * 按 JDBC 类型名推断建议的成果字段类型。
     *
     * @param jdbcType 驱动返回的类型名（如 VARCHAR2 / NUMBER / DATE）
     * @return TEXT / TEXTAREA / NUMBER / DATE
     */
    public static String suggestFieldType(String jdbcType) {
        if (jdbcType == null) {
            return "TEXT";
        }
        String t = jdbcType.trim().toUpperCase();
        if (t.contains("NUMBER") || t.contains("INT") || t.contains("DECIMAL")
                || t.contains("FLOAT") || t.contains("DOUBLE")) {
            return "NUMBER";
        }
        if (t.contains("DATE") || t.contains("TIME")) {
            return "DATE";
        }
        if (t.contains("CLOB") || t.contains("BLOB") || t.contains("LONG")) {
            return "TEXTAREA";
        }
        return "TEXT";
    }

    /**
     * 是否允许作为同步映射的目标字段类型（多值类型与附件类型一律不允许）。
     *
     * @param fieldType 字段类型码
     * @return 允许返回 true
     */
    public static boolean isMappableFieldType(String fieldType) {
        if (!FieldTypeEnum.isValid(fieldType)) {
            return false;
        }
        FieldTypeEnum t = FieldTypeEnum.of(fieldType);
        return !t.isAttachment() && !t.isMultiValue();
    }
}
