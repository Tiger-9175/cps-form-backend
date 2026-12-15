package avicit.form.dataproduct.common.context;

import avicit.form.dataproduct.common.exception.DpBizException;

/**
 * 数据标注平台 V2 请求上下文。
 *
 * <p>由 DpAuthFilter 在请求进入时写入，退出时清理；业务层只读。</p>
 */
public final class DpRequestContext {

    private static final ThreadLocal<DpRequestContext> HOLDER = new ThreadLocal<DpRequestContext>();

    private final String userId;
    private final String userName;
    private final String platform;

    private DpRequestContext(String userId, String userName, String platform) {
        this.userId = userId;
        this.userName = userName;
        this.platform = platform;
    }

    public static void set(String userId, String userName, String platform) {
        HOLDER.set(new DpRequestContext(userId, userName, platform));
    }

    public static void clear() {
        HOLDER.remove();
    }

    private static DpRequestContext current() {
        DpRequestContext context = HOLDER.get();
        if (context == null) {
            return new DpRequestContext("anonymous", "anonymous", "business");
        }
        return context;
    }

    public static String currentUserId() {
        return current().userId;
    }

    public static String currentUserName() {
        return current().userName;
    }

    public static String currentPlatform() {
        return current().platform;
    }

    public static boolean isAdmin() {
        return "admin".equalsIgnoreCase(current().platform);
    }

    public static void requireAdmin() {
        if (!isAdmin()) {
            throw new DpBizException("DP-403-001", "需要管理端权限");
        }
    }
}
