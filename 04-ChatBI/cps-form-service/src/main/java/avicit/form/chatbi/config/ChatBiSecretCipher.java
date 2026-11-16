package avicit.form.chatbi.config;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 运行设置中的敏感值（大模型 API Key）加密存储。
 *
 * <p>算法 AES/GCM/NoPadding，密钥由环境变量 {@code CHATBI_SETTING_SECRET}
 * （或 JVM 参数 {@code -Dchatbi.setting.secret}）SHA-256 派生；
 * 未配置时使用内置默认值——仅用于避免明文落库，生产应显式设置环境变量。</p>
 *
 * <p>格式：{@code enc:v1:<base64(iv[12] + ciphertext)>}；
 * 无前缀的历史明文按原值返回，便于平滑升级。</p>
 */
public final class ChatBiSecretCipher {

    private static final String PREFIX = "enc:v1:";
    private static final String DEFAULT_SECRET = "chatbi-setting-default-secret";
    private static final int IV_LENGTH = 12;
    private static final SecureRandom RANDOM = new SecureRandom();

    private ChatBiSecretCipher() {
    }

    public static String encrypt(String plain) {
        if (plain == null || plain.isEmpty()) {
            return "";
        }
        if (plain.startsWith(PREFIX)) {
            return plain;
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey(), new GCMParameterSpec(128, iv));
            byte[] cipherText = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(cipherText, 0, out, iv.length, cipherText.length);
            return PREFIX + Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException("设置项加密失败: " + e.getMessage(), e);
        }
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
            throw new IllegalStateException(
                    "设置项解密失败（CHATBI_SETTING_SECRET 可能已变更，请重新填写 API Key）", e);
        }
    }

    /** 展示用掩码：保留前 4 后 4，短值全掩。 */
    public static String mask(String plain) {
        if (plain == null || plain.isEmpty()) {
            return "";
        }
        String p = plain.trim();
        if (p.length() <= 8) {
            return "****";
        }
        return p.substring(0, 4) + "****" + p.substring(p.length() - 4);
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
