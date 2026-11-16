package avicit.form.datagovernance.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * HMAC-SHA256 Token 工具类。
 *
 * <p>使用标准 Java 加密库（无需额外依赖），生成和验证签名的认证 Token。
 * Token 格式：{@code base64(payload.timestamp).signature}，
 * 通过 {@code .} 分隔 payload 和签名。</p>
 *
 * <p>Secret 通过 {@code data-governance.auth.secret} 配置项注入，
 * 生产环境必须修改为强随机字符串（至少32字符）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
public final class TokenUtil {

    private static final Logger log = LoggerFactory.getLogger(TokenUtil.class);
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final long DEFAULT_EXPIRY_HOURS = 8;

    private TokenUtil() {
        // 工具类，禁止实例化
    }

    /**
     * 生成认证 Token。
     *
     * @param userId 用户标识
     * @param secret 签名密钥（至少 32 字符）
     * @param expiryHours Token 有效期（小时）
     * @return 签名后的 Token 字符串
     */
    public static String generateToken(String userId, String secret, long expiryHours) {
        if (userId == null || userId.isEmpty()) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (secret == null || secret.length() < 32) {
            throw new IllegalArgumentException("secret 长度不足，至少需要 32 字符");
        }
        long expiry = System.currentTimeMillis() + (expiryHours > 0 ? expiryHours : DEFAULT_EXPIRY_HOURS) * 3600_000L;
        String payload = userId + ":" + expiry;
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signature = sign(encodedPayload, secret);
        return encodedPayload + "." + signature;
    }

    /**
     * 生成认证 Token（使用默认 8 小时有效期）。
     */
    public static String generateToken(String userId, String secret) {
        return generateToken(userId, secret, DEFAULT_EXPIRY_HOURS);
    }

    /**
     * 验证 Token 并返回 userId。
     *
     * @param token  待验证的 Token
     * @param secret 签名密钥
     * @return 验证通过时返回 userId，失败返回 null
     */
    public static String validateToken(String token, String secret) {
        if (token == null || token.isEmpty() || secret == null) {
            return null;
        }
        try {
            int dotIndex = token.lastIndexOf('.');
            if (dotIndex <= 0 || dotIndex >= token.length() - 1) {
                return null;
            }
            String encodedPayload = token.substring(0, dotIndex);
            String providedSignature = token.substring(dotIndex + 1);

            // 验证签名
            String expectedSignature = sign(encodedPayload, secret);
            if (!constantTimeEquals(providedSignature, expectedSignature)) {
                log.warn("Token 签名验证失败");
                return null;
            }

            // 解码 payload
            String payload = new String(
                    Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8);
            int colonIndex = payload.lastIndexOf(':');
            if (colonIndex <= 0) {
                return null;
            }
            String userId = payload.substring(0, colonIndex);
            long expiry = Long.parseLong(payload.substring(colonIndex + 1));

            // 检查过期
            if (System.currentTimeMillis() > expiry) {
                log.warn("Token 已过期，userId={}", userId);
                return null;
            }

            return userId;
        } catch (Exception e) {
            log.warn("Token 解析失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * HMAC-SHA256 签名。
     */
    private static String sign(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
            mac.init(keySpec);
            byte[] signatureBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signatureBytes);
        } catch (Exception e) {
            throw new RuntimeException("HMAC 签名失败", e);
        }
    }

    /**
     * 常量时间字符串比较，防止时序攻击。
     */
    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        byte[] ba = a.getBytes(StandardCharsets.UTF_8);
        byte[] bb = b.getBytes(StandardCharsets.UTF_8);
        if (ba.length != bb.length) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < ba.length; i++) {
            result |= ba[i] ^ bb[i];
        }
        return result == 0;
    }
}
