package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiBoard;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户看板 DAO（全部读写都带 OWNER_USER_ID）。 */
@DS("lcqd")
public interface ChatBiBoardDao {

    List<ChatBiBoard> findByOwner(@Param("userId") String userId);

    ChatBiBoard findByIdAndOwner(@Param("id") Long id, @Param("userId") String userId);

    ChatBiBoard findFirstByOwner(@Param("userId") String userId);

    int insert(ChatBiBoard board);

    int countByOwner(@Param("userId") String userId);

    int countItemsByOwner(@Param("userId") String userId);
}
