package avicit.form.chatbi.config;

import avicit.form.chatbi.common.ChatBiException;
import avicit.form.chatbi.common.ChatBiUser;

import javax.servlet.http.HttpServletRequest;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;

/**
 * 从请求头还原当前用户（无 ThreadLocal，避免异步 SSE 线程上下文丢失）。
 *
 * <p>前端统一 encodeURIComponent 上送；此处幂等解码。
 * 取不到用户直接抛业务异常，禁止以 anonymous 落库。</p>
 */
public final class ChatBiUserContext {

    private ChatBiUserContext() {
    }

    public static ChatBiUser from(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String userId = decode(request.getHeader("X-User-Id"));
        if (userId == null || userId.trim().isEmpty() || "anonymous".equalsIgnoreCase(userId.trim())) {
            return null;
        }
        return new ChatBiUser(
                userId.trim(),
                decode(request.getHeader("X-User-Name")),
                decode(request.getHeader("X-Dept-Id")),
                clientIp(request));
    }

    public static ChatBiUser require(HttpServletRequest request) {
        ChatBiUser user = from(request);
        if (user == null) {
            throw new ChatBiException("无法识别当前登录用户，请重新登录后再使用智能问数");
        }
        return user;
    }

    private static String decode(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        if (v.isEmpty()) {
            return null;
        }
        if (v.indexOf('%') < 0) {
            return v;
        }
        try {
            return URLDecoder.decode(v, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return v;
        }
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            String first = forwarded.split(",")[0].trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        return request.getRemoteAddr();
    }
}
