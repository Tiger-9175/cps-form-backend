package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 路由日志；用于评测和别名挖掘。 */
@DS("lcqd")
public interface ChatBiRouteLogDao {

    int insert(@Param("sessionId") String sessionId,
               @Param("userId") String userId,
               @Param("question") String question,
               @Param("recallJson") String recallJson,
               @Param("candidatesJson") String candidatesJson,
               @Param("selectedMetric") String selectedMetric,
               @Param("confidence") Double confidence,
               @Param("hitMode") String hitMode,
               @Param("needClarify") String needClarify);

    Map<String, Object> stats(@Param("days") int days);

    List<Map<String, Object>> trend(@Param("days") int days);

    List<Map<String, Object>> topMetrics(@Param("days") int days,
                                         @Param("limit") int limit);

    List<Map<String, Object>> findUnmatched(@Param("days") int days,
                                            @Param("limit") int limit);
}
