package avicit.form.chatbi.dao;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 指标质量检查记录。 */
@DS("lcqd")
public interface ChatBiMetricQualityDao {

    int insert(@Param("metricCode") String metricCode,
               @Param("status") String status,
               @Param("rowCount") Long rowCount,
               @Param("columnCount") Long columnCount,
               @Param("nullRate") Double nullRate,
               @Param("latencyMs") Long latencyMs,
               @Param("message") String message,
               @Param("detailJson") String detailJson,
               @Param("checkedBy") String checkedBy);

    Map<String, Object> latest(@Param("metricCode") String metricCode);

    List<Map<String, Object>> history(@Param("metricCode") String metricCode,
                                      @Param("limit") int limit);

    List<Map<String, Object>> summary();
}
