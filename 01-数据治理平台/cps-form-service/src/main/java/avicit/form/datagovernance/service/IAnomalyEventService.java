package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.AnomalyEvent;

import java.util.Map;

public interface IAnomalyEventService extends IService<AnomalyEvent> {

    /**
     * 按严重程度分页查询
     * 2026-09-01 新增：前端 /anomaly-event/by-severity
     */
    PageResult<AnomalyEvent> pageBySeverity(String severity, int pageNum, int pageSize);

    /**
     * 异常事件统计：总数 + 按类型分布 + 按严重程度分布
     * 2026-09-01 新增：前端 /anomaly-event/stats
     * @return { total, byType: {类型:数量}, bySeverity: {级别:数量} }
     */
    Map<String, Object> getStats();
}
