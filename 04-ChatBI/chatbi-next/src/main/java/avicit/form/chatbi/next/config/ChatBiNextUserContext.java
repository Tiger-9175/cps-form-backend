package avicit.form.chatbi.next.config;

/** 当前请求的已认证用户，供控制器做字段级审计。 */
public final class ChatBiNextUserContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private ChatBiNextUserContext() {
    }

    public static void set(String userId) {
        CURRENT.set(userId);
    }

    public static String get() {
        String user = CURRENT.get();
        return user == null ? "unknown" : user;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
