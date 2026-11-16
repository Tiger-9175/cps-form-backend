package avicit.form.datagovernance.config;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;

/**
 * 请求链路追踪过滤器
 * 每次 HTTP 请求生成唯一 traceId 注入 MDC，日志中可通过 %X{traceId} 打印
 */
@Component("globalTraceIdFilter")
public class TraceIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
            MDC.put("traceId", traceId);
            String userId = request.getHeader("X-User-Id");
            if (userId != null && !userId.isEmpty()) {
                MDC.put("userId", userId);
            }
            filterChain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }
}
