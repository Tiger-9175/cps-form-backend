package avicit.form.chatbi.common;

/**
 * 当前线程的 LLM 调用上下文（会话/用户），供用量统计归属。
 * 由问数编排在调用前 set、finally clear，避免线程池泄漏。
 */
public final class ChatBiLlmContext {

    private static final ThreadLocal<String[]> CTX = new ThreadLocal<>();

    private ChatBiLlmContext() {
    }

    public static void set(String conversationId, String userId) {
        CTX.set(new String[]{conversationId, userId});
    }

    public static String getConversationId() {
        String[] v = CTX.get();
        return v == null ? null : v[0];
    }

    public static String getUserId() {
        String[] v = CTX.get();
        return v == null ? null : v[1];
    }

    public static void clear() {
        CTX.remove();
    }
}
