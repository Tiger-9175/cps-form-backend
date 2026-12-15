package avicit.form.dataproduct.config;

import avicit.form.dataproduct.common.context.DpRequestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;

/**
 * 数据标注平台 V2 身份过滤器。
 *
 * <p>作用域只到 {@code /api/form/dp/**}。B1 只负责身份透传与 Bearer 头存在性校验；
 * 正式 Token 校验在接入门户网关后补齐。</p>
 */
@Component
public class DpAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(DpAuthFilter.class);

    private static final String PREFIX = "/api/form/dp";

    @Value("${dataproduct.auth.enabled:false}")
    private boolean authEnabled;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = stripContext(request);
        return uri == null || !uri.startsWith(PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = stripContext(request);
        if (isWhitelisted(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (authEnabled) {
            String authorization = request.getHeader("Authorization");
            if (authorization == null || !authorization.startsWith("Bearer ")) {
                unauthorized(response, "缺少认证 Token");
                return;
            }
        }

        String userId = decode(request.getHeader("X-User-Id"));
        String userName = decode(request.getHeader("X-User-Name"));
        String platform = decode(request.getHeader("X-Platform"));

        if (userId == null || userId.trim().isEmpty()) {
            userId = "anonymous";
        }
        if (userName == null || userName.trim().isEmpty()) {
            userName = userId;
        }
        if (platform == null || platform.trim().isEmpty()) {
            platform = "business";
        }

        try {
            DpRequestContext.set(userId, userName, platform);
            filterChain.doFilter(request, response);
        } finally {
            DpRequestContext.clear();
        }
    }

    private boolean isWhitelisted(String path) {
        return path != null && (path.startsWith(PREFIX + "/health") || path.startsWith(PREFIX + "/config"));
    }

    private String stripContext(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && uri.startsWith(context)) {
            uri = uri.substring(context.length());
        }
        return uri;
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

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"success\":false,\"code\":\"DP-401-001\",\"message\":\""
                + message + "\",\"data\":null}");
    }
}
