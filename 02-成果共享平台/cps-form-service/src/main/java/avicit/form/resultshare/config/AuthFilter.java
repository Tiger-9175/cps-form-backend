package avicit.form.resultshare.config;

import avicit.form.resultshare.common.TokenUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;

/**
 * 认证过滤器 — Token 校验 + 用户身份注入。
 *
 * <p>从 Authorization 请求头提取 Bearer Token，验证签名和有效期，
 * 验证通过后将 userId 注入请求属性和 MDC，供下游使用。
 * 白名单路径（如 /login）跳过认证。</p>
 *
 * <p>配置项：
 * <ul>
 *   <li>{@code result-share.auth.secret} — Token 签名密钥（必填，至少32字符）</li>
 *   <li>{@code result-share.auth.enabled} — 是否启用认证（默认 true，开发环境可设为 false）</li>
 * </ul></p>
 *
 * @author resultshare Team
 * @since 2026-07-25
 */
@Component("rsAuthFilter")
public class AuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthFilter.class);
    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    /** 不需要认证的路径（白名单） */
    private static final Set<String> WHITELIST_PATHS = new HashSet<>(Arrays.asList(
            "/api/form/auth/login",
            "/api/form/auth/logout",
            "/api/form/health"
    ));

    /** Token 签名密钥（生产环境必须通过配置注入强随机值） */
    @Value("${result-share.auth.secret:}")
    private String authSecret;

    /** 认证开关（开发环境可设为 false 关闭认证） */
    @Value("${result-share.auth.enabled:true}")
    private boolean authEnabled;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }

        // 统一处理操作人标识：X-User-Id 由前端以 encodeURIComponent 编码传输，
        // 此处一次性解码还原。放在认证判断之前，保证开发模式（authEnabled=false）
        // 与生产模式的行为一致，也避免各 Controller 各自解码。
        request = new OperatorHeaderWrapper(request);

        // 白名单路径跳过认证
        if (isWhitelisted(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 认证未启用时直接放行（仅限开发环境）
        if (!authEnabled) {
            log.debug("认证已关闭（开发模式），跳过 Token 校验");
            filterChain.doFilter(request, response);
            return;
        }

        // 提取并验证 Token
        String authHeader = request.getHeader(AUTH_HEADER);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            sendUnauthorized(response, "缺少有效的认证 Token");
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        String userId = TokenUtil.validateToken(token, authSecret);
        if (userId == null) {
            sendUnauthorized(response, "Token 无效或已过期");
            return;
        }

        // 认证通过，注入用户身份
        try {
            MDC.put("userId", userId);
            request.setAttribute("userId", userId);
            // 同时设置 X-User-Id 头，兼容下游从 header 读 userId 的代码
            filterChain.doFilter(new UserIdHeaderWrapper(request, userId), response);
        } finally {
            MDC.remove("userId");
        }
    }

    /**
     * 限定作用域：成果共享平台端点统一以 /api/form/result- 开头，其余路径直接跳过，
     * 避免合并后误作用于宿主与数据治理端点（N9）。
     */
    @Override
    protected boolean shouldNotFilter(javax.servlet.http.HttpServletRequest request) {
        String uri = request.getRequestURI();
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) {
            uri = uri.substring(ctx.length());
        }
        return uri == null || !uri.startsWith("/api/form/result-");
    }

    /**
     * 判断请求路径是否在白名单中。
     */
    private boolean isWhitelisted(String path) {
        for (String whitePath : WHITELIST_PATHS) {
            if (path.startsWith(whitePath)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 返回 401 未授权响应。
     */
    private void sendUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\",\"data\":null}");
    }

    /**
     * 装饰 HttpServletRequest，重写 getHeader("X-User-Id") 返回已验证的 userId。
     * 确保下游从 Header 读 userId 的代码能获取到认证后的可信值。
     */
    private static class UserIdHeaderWrapper extends HttpServletRequestWrapper {
        private final String userId;

        UserIdHeaderWrapper(HttpServletRequest request, String userId) {
            super(request);
            this.userId = userId;
        }

        @Override
        public String getHeader(String name) {
            if ("X-User-Id".equalsIgnoreCase(name)) {
                return userId;
            }
            return super.getHeader(name);
        }
    }

    /**
     * 装饰 HttpServletRequest，对 {@code X-User-Id} 做 URL 解码。
     *
     * <p>HTTP 头部按规范只允许 ISO-8859-1 字符，中文用户名直接写入会乱码或被浏览器拒绝，
     * 因此前端统一以 {@code encodeURIComponent} 编码后传输，此处解码还原。
     * 未编码的调用方（不含 {@code %}）原样返回，保持向后兼容。</p>
     */
    private static class OperatorHeaderWrapper extends HttpServletRequestWrapper {

        OperatorHeaderWrapper(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String getHeader(String name) {
            String value = super.getHeader(name);
            return "X-User-Id".equalsIgnoreCase(name) ? decodeOperator(value) : value;
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (!"X-User-Id".equalsIgnoreCase(name)) {
                return super.getHeaders(name);
            }
            String value = decodeOperator(super.getHeader(name));
            return value == null ? super.getHeaders(name) : Collections.enumeration(Collections.singletonList(value));
        }
    }

    /**
     * 解码操作人标识（URL 编码 → UTF-8）。
     *
     * @param value 原始请求头值
     * @return 解码后的操作人标识；未编码或解码失败时返回原值
     */
    private static String decodeOperator(String value) {
        if (value == null || value.indexOf('%') < 0) {
            return value;
        }
        try {
            return URLDecoder.decode(value, "UTF-8");
        } catch (Exception e) {
            log.debug("X-User-Id 解码失败，按原值使用: {}", value);
            return value;
        }
    }
}
