package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.AnomalyEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AnomalyEventMapper extends BaseMapper<AnomalyEvent> {

    /**
     * 按严重程度分页查询异常事件
     * 2026-09-01 新增：补齐前端 /anomaly-event/by-severity 所需端点
     */
    List<AnomalyEvent> selectBySeverity(@Param("severity") String severity,
                                        @Param("offset") int offset,
                                        @Param("pageSize") int pageSize);

    /**
     * 按严重程度统计总数
     */
    long countBySeverity(@Param("severity") String severity);

    /**
     * 按事件类型分组统计
     */
    List<Map<String, Object>> selectTypeStats();

    /**
     * 按严重程度分组统计
     */
    List<Map<String, Object>> selectSeverityStats();
}
