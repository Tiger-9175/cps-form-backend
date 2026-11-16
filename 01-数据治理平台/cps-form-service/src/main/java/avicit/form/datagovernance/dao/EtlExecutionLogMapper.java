package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.common.base.BaseMapper;
import avicit.form.datagovernance.entity.EtlExecutionLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EtlExecutionLogMapper extends BaseMapper<EtlExecutionLog> {

    /**
     * 按管道主键查询执行日志（按 ID 倒序）
     */
    List<EtlExecutionLog> selectByPipelineId(@Param("pipelineId") Long pipelineId);
}
