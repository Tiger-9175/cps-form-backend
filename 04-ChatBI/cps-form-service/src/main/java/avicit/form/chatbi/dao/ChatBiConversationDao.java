package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiConversation;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 会话 DAO：全部读写带 USER_ID 过滤。 */
@DS("lcqd")
public interface ChatBiConversationDao {

    List<ChatBiConversation> findByUser(@Param("userId") String userId,
                                        @Param("keyword") String keyword);

    ChatBiConversation findById(@Param("id") String id);

    int insert(ChatBiConversation conversation);

    int touch(@Param("id") String id);

    int rename(@Param("id") String id, @Param("userId") String userId, @Param("title") String title);

    int updateTitleIfEmpty(@Param("id") String id, @Param("title") String title);

    int resetTitle(@Param("id") String id, @Param("userId") String userId);

    int softDelete(@Param("id") String id, @Param("userId") String userId);
}
