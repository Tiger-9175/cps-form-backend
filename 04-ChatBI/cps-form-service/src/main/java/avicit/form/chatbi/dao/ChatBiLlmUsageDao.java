package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiLlmUsage;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 大模型用量 DAO。 */
@DS("lcqd")
public interface ChatBiLlmUsageDao {

    int insert(ChatBiLlmUsage usage);

    Map<String, Object> stats(@Param("userId") String userId, @Param("days") int days);

    List<Map<String, Object>> byPurpose(@Param("userId") String userId, @Param("days") int days);

    List<Map<String, Object>> byDay(@Param("userId") String userId, @Param("days") int days);

    List<Map<String, Object>> byPromptVersion(@Param("userId") String userId, @Param("days") int days);

    List<ChatBiLlmUsage> recent(@Param("userId") String userId, @Param("limit") int limit);
}
