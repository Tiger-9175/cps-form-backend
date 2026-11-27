package avicit.form.chatbinext.conversation;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component("chatBiNextConversationStore")
public class ConversationStore {

    private final Map<String, ConversationState> states = new ConcurrentHashMap<>();

    public ConversationState get(String sessionId) {
        return sessionId == null ? null : states.get(sessionId);
    }

    public ConversationState getOrCreate(String sessionId) {
        return states.computeIfAbsent(sessionId, key -> {
            ConversationState state = new ConversationState();
            state.setSessionId(key);
            return state;
        });
    }

    public void clear(String sessionId) {
        if (sessionId != null) {
            states.remove(sessionId);
        }
    }
}
