package avicit.form.resultshare.common;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 请求上下文工具：读取"当前用户"与"端角色"。
 *
 * <p>复用 {@code AuthFilter} 的既有约定（对齐 02-架构设计 §3.2.5）：</p>
 * <ul>
 *   <li>当前用户 = 请求头 {@code X-User-Id}（前端 encodeURIComponent 编码，AuthFilter 的
 *       {@code OperatorHeaderWrapper} 已统一解码还原中文）；</li>
 *   <li>端角色 = 请求头 {@code X-Platform}，缺省回退查询参数 {@code platform}
 *       （取值 admin/business，非 admin 一律按 business 处理）。</li>
 * </ul>
 *
 * <p>联调期 {@code result-share.auth.enabled=false}，但用户身份恒可用，故权限判定基于本类。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public final class RequestContext {

    /** 未知用户时的兜底主体 */
    public static final String DEFAULT_OPERATOR = "system";

    private RequestContext() {
        // 工具类，禁止实例化
    }

    /**
     * 当前用户标识；无请求上下文或未携带时返回 null。
     *
     * @return 当前用户，可能为 null
     */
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

    /**
     * 当前用户姓名；无请求上下文或未携带时返回 null。
     *
     * <p>前端在 {@code X-User-Id} 之外一并下发 {@code X-User-Name}（同样 URL 编码，
     * 由 AuthFilter 的 {@code OperatorHeaderWrapper} 解码）。姓名以服务端收到的该头为准，
     * 不再信任请求体传入的姓名字段，避免冒名。</p>
     *
     * @return 当前用户姓名，可能为 null
     */
    public static String currentUserName() {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return null;
        }
        String userName = request.getHeader("X-User-Name");
        if (userName == null || userName.trim().isEmpty()) {
            return null;
        }
        return decodeHeader(userName);
    }

    /**
     * 还原前端 encodeURIComponent 编码的请求头（与 AuthFilter 对 X-User-Id 的处理保持一致）。
     *
     * <p>HTTP 头按规范只允许 ISO-8859-1，中文姓名必须编码后传输，这里按 UTF-8 还原。
     * 未编码（不含 {@code %}）的值原样返回，重复调用幂等。</p>
     */
    public static String decodeHeader(String value) {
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
            return java.net.URLDecoder.decode(v, "UTF-8");
        } catch (Exception e) {
            return v;
        }
    }

    /**
     * 当前操作人（不可为空，缺省 {@link #DEFAULT_OPERATOR}）。
     *
     * @return 操作人
     */
    public static String currentOperator() {
        String userId = currentUserId();
        return userId == null ? DEFAULT_OPERATOR : userId;
    }

    /**
     * 当前端角色：{@code admin} / {@code business}（缺省 business）。
     *
     * @return 角色
     */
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

    /**
     * 是否为 admin 端。
     *
     * @return true 表示 admin
     */
    public static boolean isAdmin() {
        return "admin".equals(platform());
    }

    private static HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest();
        }
        return null;
    }
}
