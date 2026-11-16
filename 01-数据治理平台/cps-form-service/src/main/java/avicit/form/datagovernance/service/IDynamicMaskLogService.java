package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.DynamicMaskLog;
import avicit.form.datagovernance.common.PageResult;
import java.util.List;

public interface IDynamicMaskLogService extends IService<DynamicMaskLog> {

    PageResult<DynamicMaskLog> pageByRuleId(Long ruleId, int pageNum, int pageSize);

    PageResult<DynamicMaskLog> pageByTimeRange(String startTime, String endTime, int pageNum, int pageSize);
}
