package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiBoardItem;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 看板图表项 DAO（写操作带 owner 校验，防越权）。 */
@DS("lcqd")
public interface ChatBiBoardItemDao {

    List<ChatBiBoardItem> findByBoardId(@Param("boardId") Long boardId);

    int insert(ChatBiBoardItem item);

    int updatePayload(@Param("id") Long id, @Param("userId") String userId,
                      @Param("chartType") String chartType, @Param("payloadJson") String payloadJson,
                      @Param("updateBy") String updateBy);

    int deleteByIdAndOwner(@Param("id") Long id, @Param("userId") String userId);

    int countByBoardId(@Param("boardId") Long boardId);
}
