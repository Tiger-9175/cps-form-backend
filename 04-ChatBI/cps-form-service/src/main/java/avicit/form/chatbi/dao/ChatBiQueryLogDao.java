package avicit.form.chatbi.dao;

import avicit.form.chatbi.entity.ChatBiQueryLog;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 问答审计 DAO。 */
@DS("lcqd")
public interface ChatBiQueryLogDao {

    int insert(ChatBiQueryLog log);

    List<ChatBiQueryLog> findPage(@Param("status") String status,
                                  @Param("keyword") String keyword,
                                  @Param("userId") String userId,
                                  @Param("deptId") String deptId,
                                  @Param("startTime") String startTime,
                                  @Param("endTime") String endTime,
                                  @Param("offset") int offset,
                                  @Param("limit") int limit);

    int countPage(@Param("status") String status,
                  @Param("keyword") String keyword,
                  @Param("userId") String userId,
                  @Param("deptId") String deptId,
                  @Param("startTime") String startTime,
                  @Param("endTime") String endTime);

    Map<String, Object> statsToday();

    Long p95Today();

    List<Map<String, Object>> trend7d();
}
