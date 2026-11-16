package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.entity.MdmMatchRule;

import java.util.List;

/**
 * MDM 匹配规则 Service 接口。
 * <p>
 * 负责主数据匹配规则的 CRUD 管理。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
public interface MdmMatchRuleService {

    /**
     * 根据域ID查询匹配规则列表。
     *
     * @param domainId 域ID
     * @return 匹配规则列表
     */
    List<MdmMatchRule> listRulesByDomain(Long domainId);

    /**
     * 创建匹配规则。
     *
     * @param rule 匹配规则实体
     * @return 创建后的规则
     */
    MdmMatchRule createRule(MdmMatchRule rule);

    /**
     * 更新匹配规则。
     *
     * @param rule 匹配规则实体
     * @return 更新后的规则
     */
    MdmMatchRule updateRule(MdmMatchRule rule);

    /**
     * 删除匹配规则。
     *
     * @param id 规则ID
     */
    void deleteRule(Long id);
}
