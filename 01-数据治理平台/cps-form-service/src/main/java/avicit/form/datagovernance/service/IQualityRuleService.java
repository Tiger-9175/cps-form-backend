package avicit.form.datagovernance.service;

import avicit.form.datagovernance.entity.QualityRule;

import java.util.List;
import java.util.Map;

public interface IQualityRuleService {

    List<QualityRule> findAllRules();

    QualityRule findByRuleName(String ruleName);

    void insertRule(QualityRule rule);

    void updateRule(QualityRule rule);

    void deleteRule(Long id);

    void cloneRule(Long sourceId, String newRuleName);

    /**
     * 从数据元基座自动派生质量规则（完整性/格式/值域三类）。
     * @return 派生规则列表：ruleName/ruleCategory/ruleType/elementId/elementName/logicDesc/severity
     */
    List<Map<String, Object>> deriveRulesFromDataElements();

    /**
     * 【S1】检查规则配置一致性（两个差集）。
     *
     * <p>背景：检查的<b>触发类型</b>由本表决定，<b>作用对象</b>由监控条目的 {@code CHECK_ITEMS} 决定。
     * 两边类型集合一旦不一致就会出现<b>静默不执行</b>——引擎 {@code ruleMap.get(ruleType)} 取不到规则直接
     * {@code continue}，界面上毫无提示，使用者会误以为在查。本方法把这两类问题显式暴露。</p>
     *
     * @return {@code declaredNoRule}（条目声明了但无规则 → 永不执行）、
     *         {@code enabledNoDeclared}（规则启用但无任何条目声明 → 也不执行）、
     *         {@code healthy} 布尔及两侧计数
     */
    Map<String, Object> checkConfigConsistency();

    /**
     * P0-2 标准驱动质量规则：按「数据元 → 表.字段」锚点批量生成可执行规则并落库。
     *
     * @param tableName 仅处理指定表（可选）
     * @param dryRun    true=只预览不落库
     * @return { dryRun, generated, skipped, failed, items[] }
     */
    Map<String, Object> generateRulesFromElements(String tableName, boolean dryRun);

    /**
     * 规则覆盖率看板（P0-2 度量出口）。
     *
     * @return 覆盖率汇总 / 按类型 / 按表 / 缺口明细
     */
    Map<String, Object> getRuleCoverage();
}
