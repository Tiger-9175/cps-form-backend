package avicit.form.chatbi.common;

/** 当前问数请求的用户上下文，供召回前权限过滤使用。 */
public final class ChatBiPermissionContext {

    private static final ThreadLocal<ChatBiUser> CTX = new ThreadLocal<>();

    private ChatBiPermissionContext() {
    }

    public static void set(ChatBiUser user) {
        CTX.set(user);
    }

    public static ChatBiUser get() {
        return CTX.get();
    }

    public static void clear() {
        CTX.remove();
    }
}
