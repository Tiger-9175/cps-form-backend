package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.SensitiveDiscoveryResult;
import avicit.form.datagovernance.common.PageResult;
import java.util.List;
import java.util.Map;

public interface ISensitiveDiscoveryResultService extends IService<SensitiveDiscoveryResult> {

    PageResult<SensitiveDiscoveryResult> pageByTaskId(Long taskId, int pageNum, int pageSize);

    Map<String, Object> getStats();
}
