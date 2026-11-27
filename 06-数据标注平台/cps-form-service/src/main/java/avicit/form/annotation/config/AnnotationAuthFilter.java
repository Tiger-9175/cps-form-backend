package avicit.form.annotation.config;

import avicit.form.annotation.common.TokenUtil;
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
 * 认证过滤器 —— 与宿主 result-share 的 AuthFilter 同构，作用域收敛到本平台前缀。
 *
 * <p>只处理 {@code /api/form/annotation/**}：</p>
 * <ol>
 *   <li>统一 URL 解码 {@code X-User-Id} / {@code X-User-Name}（HTTP 头只允许 ISO-8859-1）；</li>
 *   <li>{@code annotation.auth.enabled=false} 时直接放行（内网联调/门户已鉴权场景）；</li>
 *   <li>开启后校验 {@code Authorization: Bearer <token>}，校验通过的用户覆盖请求头。</li>
 * </ol>
 */
@Component
public class AnnotationAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AnnotationAuthFilter.class);

    private static final Set<String> WHITELIST = new HashSet<String>(Arrays.asList(
            "/api/form/annotation/config",
            "/api/form/annotation/health",
            "/api/form/annotation/file/preview"
    ));

    @Value("${annotation.auth.enabled:false}")
    private boolean authEnabled;

    @Value("${annotation.auth.secret:}")
    private String authSecret;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = stripContext(request);
        return uri == null || !uri.startsWith("/api/form/annotation");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        HttpServletRequest wrapped = new OperatorHeaderWrapper(request);
        String path = stripContext(request);

        if (isWhitelisted(path) || !authEnabled) {
            filterChain.doFilter(wrapped, response);
            return;
        }

        String header = wrapped.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            unauthorized(response, "缺少认证 Token");
            return;
        }
        String userId = TokenUtil.validate(header.substring(7).trim(), authSecret);
        if (userId == null) {
            unauthorized(response, "Token 无效或已过期");
            return;
        }
        try {
            MDC.put("userId", userId);
            filterChain.doFilter(new UserIdHeaderWrapper(wrapped, userId), response);
        } finally {
            MDC.remove("userId");
        }
    }

    private boolean isWhitelisted(String path) {
        if (path == null) {
            return false;
        }
        for (String p : WHITELIST) {
            if (path.startsWith(p)) {
                return true;
            }
        }
        return false;
    }

    private String stripContext(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) {
            uri = uri.substring(ctx.length());
        }
        return uri;
    }

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\",\"data\":null}");
    }

    /** URL 解码操作人标识，兼容门户传来的中文姓名。 */
    private static class OperatorHeaderWrapper extends HttpServletRequestWrapper {

        OperatorHeaderWrapper(HttpServletRequest request) {
            super(request);
        }

        @Override
        public String getHeader(String name) {
            String value = super.getHeader(name);
            if ("X-User-Id".equalsIgnoreCase(name) || "X-User-Name".equalsIgnoreCase(name)) {
                return decode(value);
            }
            return value;
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (!"X-User-Id".equalsIgnoreCase(name) && !"X-User-Name".equalsIgnoreCase(name)) {
                return super.getHeaders(name);
            }
            String value = decode(super.getHeader(name));
            return value == null ? super.getHeaders(name) : Collections.enumeration(Collections.singletonList(value));
        }

        private String decode(String value) {
            if (value == null || value.indexOf('%') < 0) {
                return value;
            }
            try {
                return URLDecoder.decode(value, "UTF-8");
            } catch (Exception e) {
                log.debug("请求头解码失败，按原值使用: {}", value);
                return value;
            }
        }
    }

    /** 认证通过后，用可信 userId 覆盖请求头。 */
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
}
