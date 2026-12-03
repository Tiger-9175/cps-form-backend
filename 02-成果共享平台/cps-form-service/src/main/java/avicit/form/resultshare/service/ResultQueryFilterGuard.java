package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.SqlIdentifierValidator;
import avicit.form.resultshare.dto.FieldFilter;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 动态查询安全守卫（对应 02-架构设计 §3.1.5 / §12 动态查询安全约定）。
 *
 * <p>职责：在把用户输入交给查询之前，确保</p>
 * <ol>
 *   <li>{@code fieldKey} 只能是"该分类可筛选字段白名单"成员，且通过
 *       {@link SqlIdentifierValidator} 的字符级校验（杜绝 {@code ${}} 注入）；</li>
 *   <li>{@code op} 只能是 {@code EQ/LIKE/IN/BETWEEN/GT/LT}；</li>
 *   <li>{@code orderBy} 只能是固定安全列白名单 ∪ 可筛选字段键。</li>
 * </ol>
 *
 * <p>所有方法均为静态纯函数，便于单元测试（{@code ResultQueryFilterGuardTest}）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Component
public class ResultQueryFilterGuard {

    /** 允许排序的固定安全列（物理列名，非用户可控；大小写不敏感匹配） */
    public static final Set<String> SAFE_ORDER_COLUMNS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList(
                    "ID", "RESULT_CODE", "RESULT_NAME", "CATEGORY_CODE", "CATEGORY_NAME",
                    "YEAR_NO", "OWNER_USER", "OWNER_ORG", "TAGS_TEXT", "STATUS",
                    "PUBLISH_TIME", "CREATE_TIME", "UPDATE_TIME")));

    /**
     * 固定安全列的「归一化」形态：去掉下划线等非字母数字并大写。
     *
     * <p>前端 vxe-table 传回的是驼峰列键（{@code resultCode / updateTime}），
     * 与物理列名（{@code RESULT_CODE / UPDATE_TIME}）不同形；这里与
     * {@code ResultQuerySqlBuilder.normalizeKey} 保持同一口径后再匹配。</p>
     */
    private static final Set<String> SAFE_ORDER_NORMALIZED = normalizeAll(SAFE_ORDER_COLUMNS);

    private static Set<String> normalizeAll(Set<String> src) {
        Set<String> out = new HashSet<String>();
        for (String c : src) {
            out.add(normalizeKey(c));
        }
        return Collections.unmodifiableSet(out);
    }

    /** 列键归一化：仅保留字母数字并大写（与 SQL 构造器一致） */
    private static String normalizeKey(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toUpperCase(s.charAt(i));
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** 允许的过滤操作符 */
    public static final Set<String> ALLOWED_OPS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList(
                    FieldFilter.OP_EQ, FieldFilter.OP_LIKE, FieldFilter.OP_IN,
                    FieldFilter.OP_BETWEEN, FieldFilter.OP_GT, FieldFilter.OP_LT)));

    /** 单次查询最多过滤条件数 */
    public static final int MAX_FILTERS = 20;

    /** IN 操作符单次最多取值数 */
    public static final int MAX_IN_VALUES = 200;

    /**
     * 校验单个过滤条件。
     *
     * @param filter          过滤条件
     * @param allowedFieldKeys 该查询允许的字段键白名单（可为空集，表示不允许任何动态过滤）
     * @throws ResultShareException 校验不通过
     */
    public static void assertFilterAllowed(FieldFilter filter, Set<String> allowedFieldKeys) {
        if (filter == null) {
            throw new ResultShareException("筛选条件不能为空");
        }
        String key = filter.getFieldKey();
        if (key == null || key.trim().isEmpty()) {
            throw new ResultShareException("筛选字段键不能为空");
        }
        String trimmedKey = key.trim();
        // 字符级安全：仅允许合法标识符字符，且不含注入关键字
        SqlIdentifierValidator.validate(trimmedKey);
        if (allowedFieldKeys == null || !allowedFieldKeys.contains(trimmedKey)) {
            throw new ResultShareException("字段不可筛选或不在白名单: " + trimmedKey);
        }
        String op = filter.getOp() == null ? null : filter.getOp().trim().toUpperCase();
        if (op == null || !ALLOWED_OPS.contains(op)) {
            throw new ResultShareException("不支持的筛选操作符: " + filter.getOp());
        }
        if (!filter.hasValues()) {
            throw new ResultShareException("筛选值不能为空: " + trimmedKey);
        }
        if (FieldFilter.OP_BETWEEN.equals(op) && filter.getValues().size() < 2) {
            throw new ResultShareException("BETWEEN 需要 2 个取值: " + trimmedKey);
        }
        if (FieldFilter.OP_IN.equals(op) && filter.getValues().size() > MAX_IN_VALUES) {
            throw new ResultShareException("IN 取值过多(>" + MAX_IN_VALUES + "): " + trimmedKey);
        }
    }

    /**
     * 批量校验过滤条件。
     *
     * @param filters          过滤条件列表（可为 null）
     * @param allowedFieldKeys 允许的字段键白名单
     * @throws ResultShareException 校验不通过
     */
    public static void assertFiltersAllowed(List<FieldFilter> filters, Set<String> allowedFieldKeys) {
        if (filters == null || filters.isEmpty()) {
            return;
        }
        if (filters.size() > MAX_FILTERS) {
            throw new ResultShareException("筛选条件过多(>" + MAX_FILTERS + ")");
        }
        for (FieldFilter f : filters) {
            assertFilterAllowed(f, allowedFieldKeys);
        }
    }

    /**
     * 校验排序字段是否合法（固定安全列 ∪ 启用字段键）。
     *
     * <p>排序不再限定「可筛选」字段：列表列只要类型可排序就应能点表头，
     * 是否可排序由前端列定义决定；动态字段键最终只作为 SQL 绑定参数使用，
     * 并由 {@link SqlIdentifierValidator} 做字符级校验，不存在拼接注入风险。</p>
     *
     * @param orderBy          排序目标（可为空，空表示使用默认排序）
     * @param allowedFieldKeys 允许的字段键白名单（该分类全部启用字段）
     * @throws ResultShareException 校验不通过
     */
    public static void assertOrderByAllowed(String orderBy, Set<String> allowedFieldKeys) {
        if (orderBy == null || orderBy.trim().isEmpty()) {
            return;
        }
        String col = orderBy.trim();
        SqlIdentifierValidator.validate(col);
        // 固定安全列：兼容 RESULT_CODE 与 resultCode 两种写法
        if (SAFE_ORDER_COLUMNS.contains(col.toUpperCase())
                || SAFE_ORDER_NORMALIZED.contains(normalizeKey(col))) {
            return;
        }
        // 启用字段键：精确匹配（fieldKey 恒为小写 field_%04d）
        if (allowedFieldKeys != null && allowedFieldKeys.contains(col)) {
            return;
        }
        throw new ResultShareException("不允许的排序字段: " + col);
    }

    /**
     * 归一化排序方向：仅显式 {@code ASC} 为升序，其余（含 null/DESC/非法值）均为 {@code DESC}。
     *
     * @param orderDir 原始方向
     * @return {@code ASC} 或 {@code DESC}
     */
    public static String normalizeOrderDir(String orderDir) {
        return (orderDir != null && "ASC".equalsIgnoreCase(orderDir.trim())) ? "ASC" : "DESC";
    }

    /**
     * 判断字段键是否命中白名单（不抛异常的便捷方法）。
     *
     * @param fieldKey         字段键
     * @param allowedFieldKeys 白名单
     * @return 命中返回 true
     */
    public static boolean isAllowedKey(String fieldKey, Set<String> allowedFieldKeys) {
        return fieldKey != null && allowedFieldKeys != null && allowedFieldKeys.contains(fieldKey.trim());
    }
}
