package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/** 只读看板分享快照。 */
@DS("lcqd")
public interface ChatBiBoardShareDao {

    int insert(@Param("token") String token,
               @Param("boardId") Long boardId,
               @Param("title") String title,
               @Param("snapshotJson") String snapshotJson,
               @Param("createdBy") String createdBy);

    Map<String, Object> findActive(@Param("token") String token);

    int incrementView(@Param("token") String token);
}
