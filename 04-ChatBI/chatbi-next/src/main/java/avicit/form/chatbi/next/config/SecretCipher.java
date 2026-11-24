package avicit.form.chatbi.next.config;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/** 与现有 ChatBI 设置兼容的 AES-GCM 解密器；仅用于迁移期读取旧配置。 */
public final class SecretCipher {

    private static final String PREFIX = "enc:v1:";
    private static final String DEFAULT_SECRET = "chatbi-setting-default-secret";
    private static final int IV_LENGTH = 12;

    private SecretCipher() {
    }

    public static String decrypt(String stored) {
        if (stored == null || stored.isEmpty()) {
            return "";
        }
        if (!stored.startsWith(PREFIX)) {
            return stored;
        }
        try {
            byte[] all = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            byte[] iv = new byte[IV_LENGTH];
            System.arraycopy(all, 0, iv, 0, IV_LENGTH);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), new GCMParameterSpec(128, iv));
            byte[] plain = cipher.doFinal(all, IV_LENGTH, all.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("旧 ChatBI API Key 解密失败，请设置 CHATBI_NEXT_LLM_API_KEY", e);
        }
    }

    private static SecretKeySpec secretKey() throws Exception {
        String secret = System.getenv("CHATBI_SETTING_SECRET");
        if (secret == null || secret.trim().isEmpty()) {
            secret = System.getProperty("chatbi.setting.secret", DEFAULT_SECRET);
        }
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(secret.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(digest, "AES");
    }
}
