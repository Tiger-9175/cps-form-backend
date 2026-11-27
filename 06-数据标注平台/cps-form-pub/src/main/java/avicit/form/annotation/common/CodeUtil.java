package avicit.form.annotation.common;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;

/**
 * 业务编码生成器：{前缀}-{yyyyMMdd}-{4 位随机}，如 TASK-20261125-8F3K。
 *
 * <p>仅用于演示与中小规模部署；唯一性最终由数据库 UK 约束保证，
 * 冲突时由调用方重试（本类提供 {@link #next} 单次生成）。</p>
 */
public final class CodeUtil {

    private static final char[] ALPHABET = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final Random RANDOM = new Random();

    private CodeUtil() {
    }

    public static String next(String prefix) {
        String day = new SimpleDateFormat("yyyyMMdd").format(new Date());
        char[] suffix = new char[4];
        for (int i = 0; i < suffix.length; i++) {
            suffix[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
        }
        return prefix + "-" + day + "-" + new String(suffix);
    }
}
