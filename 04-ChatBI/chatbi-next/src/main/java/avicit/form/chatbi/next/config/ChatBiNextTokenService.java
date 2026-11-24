package avicit.form.chatbi.next.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** 网关签名 Token：base64url(userId|timestamp|nonce|roles) + "." + base64url(HMAC-SHA256)。 */
@Service
public class ChatBiNextTokenService {

    @Value("${chatbi-next.auth.token-secret:chatbi-next-local-secret}")
    private String secret;

    @Value("${chatbi-next.auth.token-ttl-seconds:300}")
    private long ttlSeconds;

    public AuthUser verify(String token) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 2) {
            return null;
        }
        try {
            String payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String expected = sign(payload);
            if (!constantTimeEquals(expected, parts[1])) {
                return null;
            }
            String[] fields = payload.split("\\|", -1);
            if (fields.length < 2) {
                return null;
            }
            long timestamp = Long.parseLong(fields[1]);
            long age = Math.abs(System.currentTimeMillis() / 1000L - timestamp);
            if (age > ttlSeconds) {
                return null;
            }
            return new AuthUser(fields[0], fields.length > 3 ? fields[3] : "");
        } catch (Exception e) {
            return null;
        }
    }

    public String sign(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    public static class AuthUser {
        private final String userId;
        private final String roles;

        public AuthUser(String userId, String roles) {
            this.userId = userId;
            this.roles = roles;
        }

        public String getUserId() { return userId; }
        public String getRoles() { return roles; }
    }
}
