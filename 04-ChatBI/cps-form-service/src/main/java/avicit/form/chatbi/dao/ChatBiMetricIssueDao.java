package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 现场问题月度指标（及时完成率/趋势）DAO。 */
@DS("lcqd")
public interface ChatBiMetricIssueDao {

    Map<String, Object> findByPeriod(@Param("metricCode") String metricCode,
                                     @Param("period") String period);

    List<Map<String, Object>> findRecent(@Param("metricCode") String metricCode,
                                         @Param("endPeriod") String endPeriod,
                                         @Param("limit") int limit);

    String findLatestPeriod(@Param("metricCode") String metricCode);
}
