package avicit.form.annotation.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 统计 DAO（XML: dao/StatsMapper.xml），全部为聚合查询，无实体。 */
public interface StatsDao {

    Map<String, Object> selectOverview();

    List<Map<String, Object>> selectTrend(@Param("days") int days);

    List<Map<String, Object>> selectTypeDistribution();

    List<Map<String, Object>> selectTopAnnotators(@Param("limit") int limit);

    List<Map<String, Object>> selectTaskStatus();
}
