package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/** 只读结果分享快照。 */
@DS("lcqd")
public interface ChatBiShareDao {

    int insert(@Param("token") String token,
               @Param("messageId") Long messageId,
               @Param("conversationId") String conversationId,
               @Param("question") String question,
               @Param("resultJson") String resultJson,
               @Param("createdBy") String createdBy);

    Map<String, Object> findActive(@Param("token") String token);

    int incrementView(@Param("token") String token);
}
