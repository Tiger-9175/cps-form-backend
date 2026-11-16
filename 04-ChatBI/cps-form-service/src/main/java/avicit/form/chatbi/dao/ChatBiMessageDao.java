package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiMessage;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 消息 DAO。 */
@DS("lcqd")
public interface ChatBiMessageDao {

    List<ChatBiMessage> findByConversation(@Param("conversationId") String conversationId);

    ChatBiMessage findById(@Param("id") Long id);

    int insert(ChatBiMessage message);

    int countByConversation(@Param("conversationId") String conversationId);

    int deleteByConversation(@Param("conversationId") String conversationId);

    /** 删除指定消息及其之后的消息（编辑/重新生成时回退到该轮之前）。 */
    int deleteFromMessage(@Param("conversationId") String conversationId,
                          @Param("messageId") Long messageId);

    /** 回写助手结果 JSON（结论摘要等后置生成内容）。 */
    int updateResultJson(@Param("id") Long id, @Param("resultJson") String resultJson);
}
