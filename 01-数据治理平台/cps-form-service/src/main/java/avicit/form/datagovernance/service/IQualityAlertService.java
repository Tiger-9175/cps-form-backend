package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.QualityAlert;

import java.util.Map;

/**
 * 质量预警 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约。
 * 另保留质量预警原有的列表查询、详情查看、统计分布、确认预警等业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IQualityAlertService extends IService<QualityAlert> {

    /**
     * 分页获取质量预警列表
     *
     * @param type     预警类型（可选）
     * @param severity 严重程度（可选）
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 包含 total、list 的分页结果
     */
    Map<String, Object> listAlerts(String type, String severity, int pageNum, int pageSize);

    /**
     * 获取预警详情
     *
     * @param id 预警 ID
     * @return 预警详情，不存在返回 null
     */
    Map<String, Object> getAlertDetail(Long id);

    /**
     * 获取预警统计（按严重度和类型分布）
     *
     * @return 包含 severityDistribution、typeDistribution 的统计数据
     */
    Map<String, Object> getAlertStats();

    /**
     * 确认预警
     *
     * @param id       预警 ID
     * @param userName 确认人用户名
     */
    void acknowledgeAlert(Long id, String userName);
}
