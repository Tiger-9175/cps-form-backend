package avicit.form.datagovernance.mdm.dao;


import avicit.form.datagovernance.mdm.entity.MdmMatchRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 匹配规则 DAO
 *
 * @author MDM Team
 */
@Mapper
public interface MdmMatchRuleDao {

    List<MdmMatchRule> findRulesByDomainId(@Param("domainId") Long domainId);

    void insertRule(MdmMatchRule rule);

    void updateRule(MdmMatchRule rule);

    void deleteRule(@Param("id") Long id);
}
