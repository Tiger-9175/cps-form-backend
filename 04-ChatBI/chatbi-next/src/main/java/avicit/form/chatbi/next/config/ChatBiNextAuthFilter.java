package avicit.form.chatbi.next.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;

/** 新平台 API 鉴权：网关 Token 优先，兼容头可配置。 */
@Component
public class ChatBiNextAuthFilter extends OncePerRequestFilter {

    private final ChatBiNextAuditService auditService;
    private final ChatBiNextTokenService tokenService;

    @Value("${chatbi-next.auth.allow-legacy-header:true}")
    private boolean allowLegacyHeader;

    public ChatBiNextAuthFilter(ChatBiNextAuditService auditService,
                                ChatBiNextTokenService tokenService) {
        this.auditService = auditService;
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/chatbi-next")) {
            filterChain.doFilter(request, response);
            return;
        }
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())
                || "/api/chatbi-next/health".equals(path)) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = request.getHeader("X-Chatbi-Token");
        String userId = null;
        if (token != null && !token.trim().isEmpty()) {
            ChatBiNextTokenService.AuthUser user = tokenService.verify(token);
            if (user == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(
                        "{\"success\":false,\"message\":\"未认证：Token无效或已过期\"}");
                return;
            }
            userId = user.getUserId();
        } else if (allowLegacyHeader) {
            userId = decode(request.getHeader("X-User-Id"));
            if (userId == null || userId.trim().isEmpty()) {
                userId = decode(request.getHeader("X-User-Name"));
            }
        }
        if (userId == null || userId.trim().isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"未认证：缺少 X-Chatbi-Token\"}");
            return;
        }
        final String authenticatedUser = userId;
        request.setAttribute("chatbi.userId", authenticatedUser);
        ChatBiNextUserContext.set(authenticatedUser);
        try {
            filterChain.doFilter(request, response);
        } finally {
            auditService.record(authenticatedUser, request.getMethod(), path,
                    response.getStatus(), request.getQueryString());
            ChatBiNextUserContext.clear();
        }
    }

    private static String decode(String value) {
        if (value == null) {
            return null;
        }
        try {
            return URLDecoder.decode(value, "UTF-8");
        } catch (Exception e) {
            return value;
        }
    }
}
