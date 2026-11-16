package avicit.form.resultshare.config;

import avicit.form.resultshare.dto.OpenApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 开放接口鉴权过滤器（仅作用于 {@code /api/open/**}）。
 *
 * <p>与平台前端的 {@link AuthFilter}（Bearer 用户登录态）完全独立：外部系统没有用户，
 * 使用应用级静态凭据。两种传递方式任选：</p>
 * <ul>
 *   <li>{@code Authorization: App <appKey>:<appSecret>}</li>
 *   <li>{@code X-App-Key} + {@code X-App-Secret} 两个请求头</li>
 * </ul>
 *
 * <p>同时做三件事：常量时间比较密钥、按 appKey 限流、生成 requestId 写入响应头。</p>
 *
 * @author resultshare Team
 * @since 2026-11-03
 */
@Component
public class OpenApiAuthFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(OpenApiAuthFilter.class);

    /** 本过滤器只处理该前缀，其余路径直接放行 */
    private static final String PATH_PREFIX = "/api/open/";

    private static final String AUTH_HEADER = "Authorization";

    private static final String APP_PREFIX = "App ";

    /** 下游取 appKey 的 request 属性名 */
    public static final String ATTR_APP_KEY = "openApiAppKey";

    /** 下游取 requestId 的 request 属性名 */
    public static final String ATTR_REQUEST_ID = "openApiRequestId";

    @Autowired
    private OpenApiProperties properties;

    @Autowired
    private ObjectMapper objectMapper;

    /** appKey → 当前分钟窗口计数 */
    private final Map<String, Window> windows = new ConcurrentHashMap<String, Window>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path != null && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }
        return path == null || !path.startsWith(PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        request.setAttribute(ATTR_REQUEST_ID, requestId);
        response.setHeader("X-Request-Id", requestId);
        MDC.put("requestId", requestId);
        try {
            if (!properties.isEnabled()) {
                write(request, response, 503, "50002", "开放接口未启用", requestId);
                return;
            }

            String[] cred = resolveCredentials(request);
            if (cred == null) {
                write(request, response, 401, "40001",
                        "缺少凭据：请使用 Authorization: App <appKey>:<appSecret> 或 X-App-Key / X-App-Secret",
                        requestId);
                return;
            }

            OpenApiProperties.App app = properties.find(cred[0]);
            if (app == null || !safeEquals(app.getAppSecret(), cred[1])) {
                write(request, response, 401, "40001", "AppKey 或 Secret 无效", requestId);
                return;
            }

            if (!allow(app.getAppKey(), app.getRateLimitPerMinute())) {
                write(request, response, 429, "42901", "调用频率超限，请稍后再试", requestId);
                return;
            }

            request.setAttribute(ATTR_APP_KEY, app.getAppKey());
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove("requestId");
        }
    }

    /** 解析凭据，返回 [appKey, appSecret] 或 null */
    private static String[] resolveCredentials(HttpServletRequest request) {
        String auth = request.getHeader(AUTH_HEADER);
        if (auth != null && auth.startsWith(APP_PREFIX)) {
            String v = auth.substring(APP_PREFIX.length()).trim();
            int idx = v.indexOf(':');
            if (idx > 0) {
                return new String[]{v.substring(0, idx).trim(), v.substring(idx + 1).trim()};
            }
        }
        String key = request.getHeader("X-App-Key");
        String secret = request.getHeader("X-App-Secret");
        if (key != null && !key.trim().isEmpty() && secret != null) {
            return new String[]{key.trim(), secret.trim()};
        }
        return null;
    }

    /** 常量时间比较，避免时序侧信道 */
    private static boolean safeEquals(String expected, String actual) {
        if (expected == null || actual == null || expected.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    /** 固定窗口限流（单实例内存实现，够用且无额外依赖） */
    private boolean allow(String appKey, int limitPerMinute) {
        if (limitPerMinute <= 0) {
            return true;
        }
        long minute = System.currentTimeMillis() / 60000L;
        Window w = windows.get(appKey);
        if (w == null) {
            windows.putIfAbsent(appKey, new Window());
            w = windows.get(appKey);
        }
        synchronized (w) {
            if (w.minute != minute) {
                w.minute = minute;
                w.count = 0;
            }
            if (w.count >= limitPerMinute) {
                return false;
            }
            w.count++;
            return true;
        }
    }

    private void write(HttpServletRequest request, HttpServletResponse response, int httpStatus,
                       String code, String message, String requestId) throws IOException {
        response.setStatus(httpStatus);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(
                OpenApiResponse.error(code, message, requestId)));
        log.warn("开放接口拒绝: code={} msg={} uri={} requestId={}",
                code, message, request.getRequestURI(), requestId);
    }

    /** 限流窗口 */
    private static final class Window {
        private long minute = -1L;
        private int count = 0;
    }
}
