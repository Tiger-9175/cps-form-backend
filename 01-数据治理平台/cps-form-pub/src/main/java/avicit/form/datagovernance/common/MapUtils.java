package avicit.form.datagovernance.common;

import java.util.Map;

/**
 * Map 安全取值工具类
 *
 * <p>提供类型安全的 Map 取值方法，避免 NPE 和 ClassCastException。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-13
 */
public class MapUtils {

    private MapUtils() {}

    /**
     * 从 Map 中安全获取 String 值
     */
    public static String getString(Map<String, Object> map, String key) {
        return getString(map, key, "");
    }

    public static String getString(Map<String, Object> map, String key, String defaultValue) {
        if (map == null) return defaultValue;
        Object val = map.get(key);
        return val != null ? String.valueOf(val) : defaultValue;
    }

    /**
     * 从 Map 中安全获取 Integer 值
     */
    public static Integer getInteger(Map<String, Object> map, String key) {
        return getInteger(map, key, 0);
    }

    /**
     * 获取Integer。
     *
     * @param map Object>
     * @param key String
     * @param defaultValue Integer
     *
     * @return Integer 影响行数或计数
     */
    public static Integer getInteger(Map<String, Object> map, String key, Integer defaultValue) {
        if (map == null) return defaultValue;
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).intValue();
        if (val instanceof String) {
            try { return Integer.parseInt((String) val); } catch (NumberFormatException e) {}
        }
        return defaultValue;
    }

    /**
     * 从 Map 中安全获取 List 值
     */
    @SuppressWarnings("unchecked")
    public static <T> java.util.List<T> getList(Map<String, Object> map, String key) {
        if (map == null) return java.util.Collections.emptyList();
        Object val = map.get(key);
        if (val instanceof java.util.List) return (java.util.List<T>) val;
        return java.util.Collections.emptyList();
    }

    /**
     * 安全提取分页结果到目标 Map
     *
     * @param pageData 分页查询返回的 Map（期望含 list/total/pageNum/pageSize）
     * @param target   目标结果 Map
     */
    public static void extractPage(Map<String, Object> pageData, Map<String, Object> target) {
        target.put("data", getList(pageData, "list"));
        target.put("total", getInteger(pageData, "total"));
        target.put("pageNum", getInteger(pageData, "pageNum", 1));
        target.put("pageSize", getInteger(pageData, "pageSize", 20));
    }
}
