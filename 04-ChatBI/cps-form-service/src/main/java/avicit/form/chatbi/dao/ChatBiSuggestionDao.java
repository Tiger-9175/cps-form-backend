package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiSuggestion;
import com.baomidou.dynamic.datasource.annotation.DS;

import java.util.List;

/** 预设问法 DAO。 */
@DS("lcqd")
public interface ChatBiSuggestionDao {

    List<ChatBiSuggestion> findAll();

    List<ChatBiSuggestion> findEnabledByPosition(String position);

    int insert(ChatBiSuggestion suggestion);

    int update(ChatBiSuggestion suggestion);

    int deleteById(Long id);

    int count();
}
