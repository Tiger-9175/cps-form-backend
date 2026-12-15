package avicit.form.dataproduct.dashboard.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 运营看板聚合查询 DAO（XML：dashboard/dao/DpDashboardMapper.xml）。
 */
public interface DpDashboardDao {

    Map<String, Object> selectKpi();

    List<Map<String, Object>> selectTrend(@Param("days") int days);

    List<Map<String, Object>> selectTaskStatus();

    List<Map<String, Object>> selectTaskTypeDist();

    List<Map<String, Object>> selectWorkItemStatus();

    List<Map<String, Object>> selectTopAnnotators(@Param("limit") int limit);

    List<Map<String, Object>> selectRecentTasks(@Param("limit") int limit);
}
