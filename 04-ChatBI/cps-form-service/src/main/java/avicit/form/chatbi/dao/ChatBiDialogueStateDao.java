package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiDialogueState;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

/** 会话状态 DAO。 */
@DS("lcqd")
public interface ChatBiDialogueStateDao {

    ChatBiDialogueState findById(@Param("conversationId") String conversationId);

    int upsert(ChatBiDialogueState state);

    int delete(@Param("conversationId") String conversationId);
}
