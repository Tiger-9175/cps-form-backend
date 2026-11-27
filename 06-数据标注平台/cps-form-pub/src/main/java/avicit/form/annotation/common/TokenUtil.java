package avicit.form.annotation.common;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 轻量 Token 校验（HMAC-SHA256）——接入门户网关前的最小实现。
 *
 * <p>格式：{@code Base64Url(userId|expireEpochSecond|signature)}，
 * 其中 signature = HMAC-SHA256(userId|expire, secret) 的 Base64Url 前 32 位。</p>
 *
 * <p>生产环境应由统一认证中心签发/校验，本类仅用于独立部署时的兜底。</p>
 */
public final class TokenUtil {

    private TokenUtil() {
    }

    public static String issue(String userId, long ttlSeconds, String secret) {
        long expire = System.currentTimeMillis() / 1000L + ttlSeconds;
        String payload = userId + "|" + expire;
        String raw = payload + "|" + sign(payload, secret);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * @return 校验通过返回 userId，否则 null
     */
    public static String validate(String token, String secret) {
        if (token == null || token.isEmpty() || secret == null || secret.isEmpty()) {
            return null;
        }
        try {
            String raw = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
            String[] parts = raw.split("\\|");
            if (parts.length != 3) {
                return null;
            }
            long expire = Long.parseLong(parts[1]);
            if (expire < System.currentTimeMillis() / 1000L) {
                return null;
            }
            String expected = sign(parts[0] + "|" + parts[1], secret);
            return constantTimeEquals(expected, parts[2]) ? parts[0] : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String sign(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
            return b64.length() > 32 ? b64.substring(0, 32) : b64;
        } catch (Exception e) {
            throw new IllegalStateException("Token 签名失败", e);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }
}
