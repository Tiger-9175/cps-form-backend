package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiSuggestionDao;
import avicit.form.chatbi.entity.ChatBiSuggestion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/** 预设问法管理。 */
@Service
public class ChatBiSuggestionService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiSuggestionService.class);

    private final ChatBiSuggestionDao suggestionDao;
    private final ChatBiSemanticCacheService cache;

    public ChatBiSuggestionService(ChatBiSuggestionDao suggestionDao, ChatBiSemanticCacheService cache) {
        this.suggestionDao = suggestionDao;
        this.cache = cache;
    }

    public List<ChatBiSuggestion> list() {
        return suggestionDao.findAll();
    }

    public void save(ChatBiSuggestion s, ChatBiUser user) {
        if (s == null || isBlank(s.getContent())) {
            throw new IllegalArgumentException("预设问法内容不能为空");
        }
        String content = s.getContent().trim();
        if (content.length() > 200) {
            throw new IllegalArgumentException("预设问法内容不能超过200字符");
        }
        String position = isBlank(s.getPosition()) ? "CHAT" : s.getPosition().trim().toUpperCase();
        if (!"CHAT".equals(position) && !"SCHEMA".equals(position)) {
            throw new IllegalArgumentException("展示位置只能是 CHAT 或 SCHEMA");
        }
        s.setContent(content);
        s.setPosition(position);
        s.setSortNo(s.getSortNo() == null ? 0 : s.getSortNo());
        s.setEnabled(s.getEnabled() == null ? 1 : s.getEnabled());
        s.setUpdateBy(user == null ? null : user.getUserId());

        if (s.getId() != null) {
            suggestionDao.update(s);
        } else {
            s.setCreateBy(user == null ? null : user.getUserId());
            suggestionDao.insert(s);
        }
        cache.load();
        log.info("ChatBI suggestion saved: {} ({}) by {}", content, position,
                user == null ? "-" : user.getUserId());
    }

    public void delete(Long id, ChatBiUser user) {
        if (id == null) {
            throw new IllegalArgumentException("预设问法ID不能为空");
        }
        if (suggestionDao.deleteById(id) == 0) {
            throw new IllegalArgumentException("预设问法不存在: " + id);
        }
        cache.load();
        log.info("ChatBI suggestion deleted: {} by {}", id, user == null ? "-" : user.getUserId());
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
