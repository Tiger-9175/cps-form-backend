package avicit.form.agentmarket.supermarket.util;

import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 免密登录票据签名器（v2）。
 *
 * <p>格式：{@code v2.<b64url(payload)>.<b64url(HMAC-SHA256(secret, "v2.<b64url(payload)>"))>}，
 * Base64URL 均不带填充，签名原文必须是 ASCII 字符串。与 cps-oidc 的 verify_trust_ticket 一致。
 *
 * <p>payload 字段：iss、aud、purpose=agent_launch、sub（CPS 登录名）、client_id、
 * launch_id、challenge、jti、iat、exp；身份字段 login_name、name、email、no。
 *
 * <p><b>身份字段为什么放在票据里</b>：签票前 CPS 后端已经按当前登录人查过一次用户库，
 * 确认账号有效并取到姓名、邮箱。把结果一起签进票据后，IdP 只需验签、不必再连数据库，
 * 免密链路因此不依赖 IdP 的 /admin 数据库配置。sub 固定等于 CPS 登录名，
 * name/email 的口径与密码登录完全一致（邮箱为空时用 {@code 登录名@cps.local}），
 * 避免同一个人被目标系统关联成两个账号。
 *
 * @author cps5-dev
 */
public final class AgentTicketSigner {

    private static final String VERSION = "v2";
    private static final String PURPOSE = "agent_launch";
    private static final String HMAC_ALG = "HmacSHA256";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private AgentTicketSigner() {
    }

    /**
     * 兼容旧调用的签名入口（只带 sub，不含身份字段）。
     *
     * <p>IdP 在票据缺身份字段时会回退查库，因此该入口仅用于兼容期；
     * 新代码请使用带 {@code name}/{@code email} 的重载。
     */
    public static String sign(String secret, String issuer, String audience, String sub,
                              String clientId, String launchId, String challenge, int ttlSeconds) {
        return sign(secret, issuer, audience, sub, clientId, launchId, challenge, ttlSeconds,
                "", "", "");
    }

    /**
     * 签发带身份字段的票据。
     *
     * @param name  姓名（CPS SYS_USER.NAME，为空时用登录名）
     * @param email 邮箱（CPS SYS_USER.EMAIL，为空时用 {@code 登录名@cps.local}）
     * @param no    用户编号，可为空
     */
    public static String sign(String secret, String issuer, String audience, String sub,
                              String clientId, String launchId, String challenge, int ttlSeconds,
                              String name, String email, String no) {
        if (secret == null || secret.trim().isEmpty()) {
            throw new IllegalStateException("未配置 CPS_AGENT_MARKET_SECRET，无法签发免密票据");
        }
        if (sub == null || sub.trim().isEmpty()) {
            throw new IllegalStateException("sub 为空，无法签发免密票据");
        }

        long now = System.currentTimeMillis() / 1000L;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("iss", issuer);
        payload.put("aud", audience);
        payload.put("purpose", PURPOSE);
        payload.put("sub", sub);
        payload.put("login_name", sub);   // 身份口径：登录名即 sub，不另存别名
        payload.put("name", isBlank(name) ? sub : name.trim());
        payload.put("email", isBlank(email) ? sub + "@cps.local" : email.trim());
        payload.put("no", isBlank(no) ? "" : no.trim());
        payload.put("client_id", clientId);
        payload.put("launch_id", launchId);
        payload.put("challenge", challenge);
        payload.put("jti", UUID.randomUUID().toString().replace("-", ""));
        payload.put("iat", now);
        payload.put("exp", now + ttlSeconds);

        String body;
        try {
            body = VERSION + "." + b64Url(MAPPER.writeValueAsBytes(payload));
        } catch (Exception e) {
            throw new IllegalStateException("票据序列化失败", e);
        }
        return body + "." + b64Url(hmac(secret.trim(), body));
    }

    private static byte[] hmac(String secret, String text) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALG));
            return mac.doFinal(text.getBytes(StandardCharsets.US_ASCII));
        } catch (Exception e) {
            throw new IllegalStateException("票据签名失败", e);
        }
    }

    private static String b64Url(byte[] raw) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
