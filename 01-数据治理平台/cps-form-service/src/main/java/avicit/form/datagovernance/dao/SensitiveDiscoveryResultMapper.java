package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.SensitiveDiscoveryResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface SensitiveDiscoveryResultMapper extends BaseMapper<SensitiveDiscoveryResult> {

    List<SensitiveDiscoveryResult> selectByTaskId(@Param("taskId") Long taskId, @Param("offset") int offset, @Param("pageSize") int pageSize);
    long countByTaskId(@Param("taskId") Long taskId);

    List<Map<String, Object>> selectTypeStats();
}
