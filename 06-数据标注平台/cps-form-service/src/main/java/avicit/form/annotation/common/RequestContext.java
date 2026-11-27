package avicit.form.annotation.common;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 请求上下文：当前用户与端角色。
 *
 * <p>完全复用 CPS-FORM 既有约定（AuthFilter 已统一解码）：</p>
 * <ul>
 *   <li>{@code X-User-Id}：门户登录用户标识，前端 encodeURIComponent 编码；</li>
 *   <li>{@code X-User-Name}：展示名，可选；</li>
 *   <li>{@code X-Platform}：{@code admin} / {@code business}，缺省按 business。</li>
 * </ul>
 */
public final class RequestContext {

    public static final String DEFAULT_OPERATOR = "anonymous";

    private RequestContext() {
    }

    public static String currentUserId() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String userId = request.getHeader("X-User-Id");
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        return userId.trim();
    }

    public static String currentUserName() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String name = request.getHeader("X-User-Name");
        return name == null || name.trim().isEmpty() ? null : name.trim();
    }

    public static String currentOperator() {
        String userId = currentUserId();
        return userId == null ? DEFAULT_OPERATOR : userId;
    }

    public static String currentOperatorName() {
        String name = currentUserName();
        return name == null ? currentOperator() : name;
    }

    public static String platform() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return "business";
        }
        String p = request.getHeader("X-Platform");
        if (p == null || p.trim().isEmpty()) {
            p = request.getParameter("platform");
        }
        if (p == null) {
            return "business";
        }
        return "admin".equalsIgnoreCase(p.trim()) ? "admin" : "business";
    }

    public static boolean isAdmin() {
        return "admin".equals(platform());
    }

    /** 管理端动作守卫：业务端调用直接拒绝。 */
    public static void requireAdmin() {
        if (!isAdmin()) {
            throw new BizException("该操作仅限管理端执行");
        }
    }

    private static HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest();
        }
        return null;
    }
}
