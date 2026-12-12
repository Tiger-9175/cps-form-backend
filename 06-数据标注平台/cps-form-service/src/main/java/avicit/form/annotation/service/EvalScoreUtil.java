package avicit.form.annotation.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 评测评分工具：归一化、精确匹配、字符级 F1。
 * 与 EvalRunService.autoRun 共用，便于单元测试。
 */
public final class EvalScoreUtil {

    public static final double PASS_F1 = 0.8;

    private EvalScoreUtil() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    public static boolean exact(String answer, String gold) {
        String a = normalize(answer);
        String g = normalize(gold);
        return !g.isEmpty() && g.equals(a);
    }

    /** 字符级 F1，入参可为原始文本。 */
    public static double f1(String answer, String gold) {
        return charF1(normalize(answer), normalize(gold));
    }

    public static boolean passed(String answer, String gold) {
        return exact(answer, gold) || f1(answer, gold) >= PASS_F1;
    }

    public static BigDecimal score(String answer, String gold) {
        if (exact(answer, gold)) {
            return new BigDecimal("100");
        }
        return BigDecimal.valueOf(f1(answer, gold) * 100).setScale(2, RoundingMode.HALF_UP);
    }

    static double charF1(String answer, String gold) {
        if (answer.isEmpty() || gold.isEmpty()) {
            return 0;
        }
        Map<Character, Integer> counts = new LinkedHashMap<Character, Integer>();
        for (int i = 0; i < gold.length(); i++) {
            char c = gold.charAt(i);
            Integer n = counts.get(c);
            counts.put(c, n == null ? 1 : n + 1);
        }
        int common = 0;
        for (int i = 0; i < answer.length(); i++) {
            char c = answer.charAt(i);
            Integer n = counts.get(c);
            if (n != null && n > 0) {
                common++;
                counts.put(c, n - 1);
            }
        }
        double precision = common / (double) answer.length();
        double recall = common / (double) gold.length();
        if (precision + recall == 0) {
            return 0;
        }
        return 2 * precision * recall / (precision + recall);
    }
}
