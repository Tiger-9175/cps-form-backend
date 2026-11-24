package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dto.ChatBiAskResult;
import org.springframework.stereotype.Service;

/**
 * 问数统一入口：Controller 只依赖 Facade，不直接依赖编排实现。
 * Phase 0 先做行为不变的适配层，后续再将路由、计划、执行拆到独立模块。
 */
@Service
public class ChatBiAskFacade {

    private final ChatBiChatService chatService;

    public ChatBiAskFacade(ChatBiChatService chatService) {
        this.chatService = chatService;
    }

    public ChatBiAskResult ask(String question, String sessionId, ChatBiUser user,
                               Listener listener, boolean appendUser) {
        ChatBiChatService.StepListener delegate = new ChatBiChatService.StepListener() {
            @Override
            public void onStep(String stage, String message) {
                if (listener != null) {
                    listener.onStep(stage, message);
                }
            }

            @Override
            public void onSql(String sql, String thought, int attempt) {
                if (listener != null) {
                    listener.onSql(sql, thought, attempt);
                }
            }
        };
        return chatService.ask(question, sessionId, user, delegate, appendUser);
    }

    public void cancel(String sessionId) {
        chatService.cancel(sessionId);
    }

    public void clearHistory(String sessionId) {
        chatService.clearHistory(sessionId);
    }

    public String summarize(Long messageId, ChatBiUser user) {
        return chatService.summarize(messageId, user);
    }

    public int metricCount() {
        return chatService.metricCount();
    }

    public int apiCount() {
        return chatService.apiCount();
    }

    /** Controller/SSE 使用的最小回调接口。 */
    public interface Listener {
        default void onStep(String stage, String message) {
        }

        default void onSql(String sql, String thought, int attempt) {
        }
    }
}
