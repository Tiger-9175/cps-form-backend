package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.entity.QualitySpcResult;

import java.util.List;

public interface IQualitySpcResultService extends IService<QualitySpcResult> {

    /**
     * 重算某规则的 SPC 控制图数据（P1 建设，2026-08-31）
     *
     * <p>数据源：DG_QUALITY_ISSUE 按天聚合该规则（RULE_NAME 关联）的日新增问题数，
     * 构成 c 图（缺陷计数控制图）序列。计算 CL/σ/UCL/LCL 与判异结果，
     * 删除该规则近 days 天旧记录后幂等写入。返回重算后的完整 SPC 点序列。</p>
     *
     * @param ruleId 质量规则 ID（对应 QUALITY_RULE.ID）
     * @param days   统计窗口天数（默认 30）
     * @return 按 CHECK_DATE 升序的 SPC 点列表
     */
    List<QualitySpcResult> recalculate(Long ruleId, int days);

    /**
     * 查询某规则近 days 天的 SPC 点（按 CHECK_DATE 升序）。
     *
     * @param ruleId 质量规则 ID
     * @param days   统计窗口天数
     * @return SPC 点列表（无数据时为空列表）
     */
    List<QualitySpcResult> listByRule(Long ruleId, int days);
}
