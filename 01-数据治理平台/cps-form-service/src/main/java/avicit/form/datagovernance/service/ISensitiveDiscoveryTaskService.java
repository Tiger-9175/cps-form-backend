package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.SensitiveDiscoveryTask;

public interface ISensitiveDiscoveryTaskService extends IService<SensitiveDiscoveryTask> {

    /**
     * 启动发现任务：状态置 RUNNING 并写入开始时间。
     * @return 更新后的任务；任务不存在时返回 null
     */
    SensitiveDiscoveryTask startTask(Long id);

    /**
     * 停止发现任务：状态置 COMPLETED 并写入结束时间。
     * 注：DB 约束 CK_SDT_STATUS 仅允许 PENDING/RUNNING/COMPLETED/FAILED，故停止态用 COMPLETED。
     * @return 更新后的任务；任务不存在时返回 null
     */
    SensitiveDiscoveryTask stopTask(Long id);
}
