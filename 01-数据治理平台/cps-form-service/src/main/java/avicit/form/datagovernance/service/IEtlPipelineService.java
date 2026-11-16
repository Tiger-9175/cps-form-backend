package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.EtlExecutionLog;
import avicit.form.datagovernance.entity.EtlPipeline;

import java.util.List;
import java.util.Map;

public interface IEtlPipelineService extends IService<EtlPipeline> {

    /** 启动管道（status -> RUNNING） */
    Map<String, Object> start(Long id);

    /** 停止管道（status -> PAUSED） */
    Map<String, Object> stop(Long id);

    /** 手动执行管道（更新最后运行信息并写入执行日志） */
    Map<String, Object> execute(Long id);

    /** 查询管道执行日志 */
    List<EtlExecutionLog> getLogs(Long pipelineId);
}
