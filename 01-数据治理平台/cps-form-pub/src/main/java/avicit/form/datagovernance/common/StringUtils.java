package avicit.form.datagovernance.common;

import java.util.ArrayList;
import java.util.List;

public class StringUtils {

    private StringUtils() {
    }

    /**
     * 将请求体中的 id 列表安全地转换为 {@code List<Long>}。
     *
     * <p>解决 Jackson 将 JSON 数字数组反序列化为 {@code List<Integer>} 后，
     * 直接 {@code (List<Long>) body.get("ids")} 强转触发 {@link ClassCastException} 的问题。
     * 逐元素转为 Long，兼容 Integer/Long/String 等数值形态。</p>
     *
     * @param idsObj 原始对象（通常来自 {@code Map.get("ids")}）
     * @return Long 列表；入参为 null 或非 List 时返回 null
     */
    public static List<Long> toLongList(Object idsObj) {
        if (idsObj == null) {
            return null;
        }
        if (!(idsObj instanceof List)) {
            return null;
        }
        List<Long> result = new ArrayList<>();
        for (Object o : (List<?>) idsObj) {
            if (o != null) {
                result.add(Long.valueOf(o.toString()));
            }
        }
        return result;
    }

    /**
     * 方法：calculateNameSimilarity。
     *
     * @param s1 String
     * @param s2 String
     *
     * @return double 结果对象
     */
    public static double calculateNameSimilarity(String s1, String s2) {
        if (s1 == null || s2 == null) {
            return 0.0;
        }
        if (s1.equals(s2)) {
            return 1.0;
        }
        if (s1.contains(s2) || s2.contains(s1)) {
            return 0.8;
        }
        String s1NoUnderscore = s1.replace("_", "");
        String s2NoUnderscore = s2.replace("_", "");
        if (s1NoUnderscore.equals(s2NoUnderscore)) {
            return 0.9;
        }
        if (s1NoUnderscore.contains(s2NoUnderscore) || s2NoUnderscore.contains(s1NoUnderscore)) {
            return 0.7;
        }
        int commonChars = 0;
        for (int i = 0; i < s1.length(); i++) {
            if (s2.indexOf(s1.charAt(i)) >= 0) {
                commonChars++;
            }
        }
        return (commonChars * 2.0 / (s1.length() + s2.length())) * 0.6;
    }
}
