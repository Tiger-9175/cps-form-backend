package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.EtlExecutionLog;

import java.util.List;

public interface IEtlExecutionLogService extends IService<EtlExecutionLog> {

    /**
     * 按管道主键查询执行日志
     */
    List<EtlExecutionLog> listByPipelineId(Long pipelineId);
}
