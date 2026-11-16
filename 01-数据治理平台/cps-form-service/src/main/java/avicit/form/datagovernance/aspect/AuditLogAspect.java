package avicit.form.datagovernance.aspect;

import avicit.form.datagovernance.annotation.AuditLog;
import avicit.form.datagovernance.service.AuditLogService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 审计日志 AOP 切面
 *
 * <p>拦截所有标注 {@link AuditLog} 注解的 Service 方法，在方法正常返回后记录成功日志，
 * 在方法抛出异常后记录失败日志，统一写入 DATA_ACCESS_AUDIT_LOG 表。</p>
 *
 * <p>用户身份获取顺序（适配本项目基于 {@code AuthFilter} 的 JWT 认证机制）：
 * <ol>
 *   <li>MDC 中的 userId（由 AuthFilter 在请求线程注入）</li>
 *   <li>HttpServletRequest 的 "userId" 属性</li>
 *   <li>请求头 "X-User-Id"（由 AuthFilter 的 UserIdHeaderWrapper 注入）</li>
 *   <li>以上均为空时回退为 "SYSTEM"</li>
 * </ol></p>
 *
 * <p>IP 地址从 HttpServletRequest 获取，支持 X-Forwarded-For / X-Real-IP 代理头。</p>
 *
 * <p>注意：审计日志写入失败不会影响主业务流程，异常仅记录日志。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Aspect
@Component
public class AuditLogAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditLogAspect.class);

    @Autowired
    private AuditLogService auditLogService;

    /**
     * 方法正常返回后记录成功审计日志
     *
     * @param joinPoint 连接点
     * @param auditLog  注解实例
     * @param result    方法返回值
     */
    @AfterReturning(pointcut = "@annotation(auditLog)", returning = "result")
    public void afterReturning(JoinPoint joinPoint, AuditLog auditLog, Object result) {
        writeAuditLog(auditLog, true, "SUCCESS", null);
    }

    /**
     * 方法抛出异常后记录失败审计日志
     *
     * @param joinPoint 连接点
     * @param auditLog  注解实例
     * @param ex        抛出的异常
     */
    @AfterThrowing(pointcut = "@annotation(auditLog)", throwing = "ex")
    public void afterThrowing(JoinPoint joinPoint, AuditLog auditLog, Throwable ex) {
        writeAuditLog(auditLog, false, "FAIL", ex != null ? ex.getMessage() : null);
    }

    /**
     * 写入审计日志（统一入口，捕获所有异常避免影响主业务）
     */
    private void writeAuditLog(AuditLog auditLog, boolean success, String result, String errorMsg) {
        try {
            String userName = getCurrentUser();
            String ipAddress = getIpAddress();
            String detail = auditLog.detail();
            if (!success && errorMsg != null && !errorMsg.isEmpty()) {
                detail = (detail == null || detail.isEmpty() ? "" : detail + " - ") + "异常: " + errorMsg;
            }
            auditLogService.writeLog(auditLog.operationType(), userName, auditLog.tableName(),
                    ipAddress, success, result, detail);
        } catch (Exception e) {
            log.error("AOP 记录审计日志失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 获取当前操作用户名。
     * 适配本项目基于 AuthFilter 的 JWT 认证机制：优先从 MDC 读取 userId，
     * 其次从 request 属性 / X-User-Id 头读取，均为空时返回 "SYSTEM"。
     */
    private String getCurrentUser() {
        try {
            // 1. 优先从 MDC 获取（AuthFilter 注入，与请求线程绑定）
            String userId = MDC.get("userId");
            if (userId != null && !userId.isEmpty()) {
                return userId;
            }
            // 2. 从 HttpServletRequest 属性 / 头获取
            HttpServletRequest request = getRequest();
            if (request != null) {
                Object attrUser = request.getAttribute("userId");
                if (attrUser != null && !attrUser.toString().isEmpty()) {
                    return attrUser.toString();
                }
                String headerUser = request.getHeader("X-User-Id");
                if (headerUser != null && !headerUser.isEmpty()) {
                    return headerUser;
                }
            }
        } catch (Exception e) {
            log.debug("获取当前用户失败，回退为 SYSTEM: {}", e.getMessage());
        }
        return "SYSTEM";
    }

    /**
     * 获取客户端 IP 地址，支持反向代理场景（X-Forwarded-For / X-Real-IP）。
     */
    private String getIpAddress() {
        try {
            HttpServletRequest request = getRequest();
            if (request == null) {
                return "-";
            }
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("X-Real-IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }
            // 多级代理时取第一个非 unknown IP
            if (ip != null && ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            return ip != null ? ip : "-";
        } catch (Exception e) {
            log.debug("获取客户端 IP 失败，回退为 '-': {}", e.getMessage());
        }
        return "-";
    }

    /**
     * 从 RequestContextHolder 获取当前请求的 HttpServletRequest（可能为空，如异步线程场景）
     */
    private HttpServletRequest getRequest() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attrs != null ? attrs.getRequest() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
