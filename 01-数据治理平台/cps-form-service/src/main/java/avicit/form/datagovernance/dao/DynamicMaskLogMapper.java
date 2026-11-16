package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.DynamicMaskLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface DynamicMaskLogMapper extends BaseMapper<DynamicMaskLog> {

    List<DynamicMaskLog> selectByRuleId(@Param("ruleId") Long ruleId, @Param("offset") int offset, @Param("pageSize") int pageSize);
    long countByRuleId(@Param("ruleId") Long ruleId);

    List<DynamicMaskLog> selectByTimeRange(@Param("startTime") String startTime, @Param("endTime") String endTime, @Param("offset") int offset, @Param("pageSize") int pageSize);
    long countByTimeRange(@Param("startTime") String startTime, @Param("endTime") String endTime);
}
