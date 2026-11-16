package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.AlertRule;

import java.util.Map;

/**
 * 预警规则 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约。
 * 额外保留规则测试等业务方法。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IAlertRuleService extends IService<AlertRule> {

    /**
     * 测试预警规则：解析 conditionJson，根据 metric 查询对应指标当前值，
     * 比较是否触发，并返回示例记录。
     *
     * @param id 规则 ID
     * @return 测试结果（包含 matched / matchedCount / sampleRecord 等），规则不存在时返回 null
     */
    Map<String, Object> test(Long id);
}
