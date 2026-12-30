package avicit.form.dataproduct.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** 内容 hash：SHA-256。 */
public final class DpHashUtil {

    private DpHashUtil() {
    }

    public static String sha256(String text) {
        if (text == null) {
            text = "";
        }
        return sha256(text.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(byte[] data) {
        if (data == null) {
            data = new byte[0];
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(data);
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 计算失败", e);
        }
    }
}
