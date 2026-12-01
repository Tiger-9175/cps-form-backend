package avicit.form.datagovernance.mdm.util;

import org.slf4j.MDC;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 主数据模块的「当前操作人」统一取值入口。
 *
 * <p><b>为什么需要这个类（2026-12-01）</b></p>
 *
 * <p>排查发现 MDM 模块有多处把操作人写死成 {@code "admin"}：</p>
 * <ul>
 *   <li>{@code MdmRecordController#batchImport}：{@code params.get("operator") == null ? "admin"}</li>
 *   <li>{@code MdmRecordServiceImpl#mergeRecords}：{@code str(params.get("operator"), "admin")}</li>
 *   <li>{@code MdmRecordServiceImpl} 三处版本快照：{@code snapshotVersion(record, "CREATE", "admin", ...)}</li>
 * </ul>
 * <p>后果：无论谁登录，合并日志、版本变更人、导入操作人全部记成 admin，
 * 审计完全失真，无法追溯真实操作者。</p>
 *
 * <p><b>为什么不在前端取</b>：操作人属于审计字段，前端传值可被任意伪造
 * （打开 F12 就能改），必须由后端从可信来源获取。</p>
 *
 * <p><b>取值顺序</b>（与 {@code DataStandardItemServiceImpl#currentUser()} 保持一致）：</p>
 * <ol>
 *   <li>{@code MDC.get("userId")} —— AuthFilter 注入，常规 Web 请求都能取到；</li>
 *   <li>{@code request.getAttribute("userId")} —— 拦截器写入请求域时；</li>
 *   <li>{@code X-User-Id} 请求头 —— 服务间调用时显式传递；</li>
 *   <li>兜底 {@code "SYSTEM"} —— 定时任务、消息消费等无 Web 上下文的场景。</li>
 * </ol>
 *
 * <p><b>注意</b>：第 3 级（请求头）是明文可伪造的，只在内网可信环境下可接受。
 * 若将来开放外网访问，应去掉该级并改用 JWT/Session 校验。</p>
 *
 * @author datagovernance Team
 */
public final class MdmUserContext {

    /** 无登录上下文时的兜底操作人 */
    public static final String SYSTEM = "SYSTEM";

    private MdmUserContext() {
        // 工具类禁止实例化
    }

    /**
     * 获取当前操作人。
     *
     * @return 登录用户 ID；取不到时返回 {@link #SYSTEM}
     */
    public static String currentUser() {
        // ① MDC（AuthFilter 注入，最可靠）
        try {
            String userId = MDC.get("userId");
            if (isNotBlank(userId)) {
                return userId;
            }
        } catch (Exception ignore) {
            // MDC 不可用时继续兜底
        }

        // ② 请求属性 / X-User-Id 头
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                Object attr = req.getAttribute("userId");
                if (attr != null && isNotBlank(attr.toString())) {
                    return attr.toString();
                }
                String header = req.getHeader("X-User-Id");
                if (isNotBlank(header)) {
                    return header;
                }
            }
        } catch (Exception ignore) {
            // 非 Web 上下文（定时任务等）走兜底
        }

        // ③ 兜底
        return SYSTEM;
    }

    /**
     * 取当前操作人，但显式传入的值优先。
     *
     * <p>用于「调用方可能显式指定操作人」的场景（如系统任务代操作），
     * 避免覆盖掉有意义的显式值。</p>
     *
     * @param explicit 显式指定的操作人，可为空
     * @return 显式值非空则返回它，否则返回 {@link #currentUser()}
     */
    public static String currentUserOrDefault(String explicit) {
        return isNotBlank(explicit) ? explicit.trim() : currentUser();
    }

    private static boolean isNotBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
