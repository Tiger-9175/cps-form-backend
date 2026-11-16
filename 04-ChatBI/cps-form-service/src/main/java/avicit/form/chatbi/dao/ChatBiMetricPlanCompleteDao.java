package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 各车间计划完成率 DAO。 */
@DS("lcqd")
public interface ChatBiMetricPlanCompleteDao {

    List<Map<String, Object>> findByPeriod(@Param("period") String period);

    String findLatestPeriod();
}
