package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiConversationDao;
import avicit.form.chatbi.dao.ChatBiMessageDao;
import avicit.form.chatbi.dao.ChatBiShareDao;
import avicit.form.chatbi.entity.ChatBiConversation;
import avicit.form.chatbi.entity.ChatBiMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** 结果快照分享：token 只读、7 天过期、不暴露会话其他内容。 */
@Service
public class ChatBiShareService {

    private final ChatBiShareDao shareDao;
    private final ChatBiMessageDao messageDao;
    private final ChatBiConversationDao conversationDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiShareService(ChatBiShareDao shareDao,
                              ChatBiMessageDao messageDao,
                              ChatBiConversationDao conversationDao) {
        this.shareDao = shareDao;
        this.messageDao = messageDao;
        this.conversationDao = conversationDao;
    }

    public String create(Long messageId, ChatBiUser user) {
        if (messageId == null) {
            throw new IllegalArgumentException("消息ID不能为空");
        }
        ChatBiMessage message = messageDao.findById(messageId);
        if (message == null) {
            throw new IllegalArgumentException("消息不存在");
        }
        ChatBiConversation conversation = conversationDao.findById(message.getConversationId());
        if (conversation == null || user == null
                || !user.getUserId().equals(conversation.getUserId())) {
            throw new IllegalArgumentException("无权分享该消息");
        }
        String resultJson = message.getResultJson();
        if (resultJson == null || resultJson.trim().isEmpty()) {
            throw new IllegalArgumentException("该消息没有可分享的结果");
        }
        String question = null;
        try {
            JsonNode root = objectMapper.readTree(resultJson);
            question = root.path("question").asText(null);
        } catch (Exception ignored) {
            // 结果不是标准 JSON 时仍允许分享原文
        }
        if (question == null || question.trim().isEmpty()) {
            question = message.getContent();
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        shareDao.insert(token, messageId, message.getConversationId(),
                truncate(question, 2000), resultJson, user.getUserId());
        return token;
    }

    public Map<String, Object> snapshot(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("分享令牌不能为空");
        }
        Map<String, Object> row = shareDao.findActive(token.trim());
        if (row == null) {
            throw new IllegalArgumentException("分享已过期或不存在");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("question", row.get("question"));
        data.put("createTime", row.get("createTime"));
        data.put("viewCount", row.get("viewCount"));
        Object raw = row.get("resultJson");
        if (raw != null) {
            String text = textOf(raw);
            try {
                data.put("result", objectMapper.readTree(text));
            } catch (Exception e) {
                data.put("resultRaw", text);
            }
        }
        shareDao.incrementView(token.trim());
        return data;
    }

    private static String textOf(Object raw) {
        try {
            if (raw instanceof java.sql.Clob) {
                java.sql.Clob clob = (java.sql.Clob) raw;
                return clob.getSubString(1, (int) clob.length());
            }
        } catch (Exception ignored) {
            // fall through to String.valueOf
        }
        return String.valueOf(raw);
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
