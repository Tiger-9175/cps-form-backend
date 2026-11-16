package avicit.form.datagovernance.mdm.dao;


import avicit.form.datagovernance.mdm.entity.MdmAttributeDef;
import avicit.form.datagovernance.mdm.entity.MdmCodeRule;
import avicit.form.datagovernance.mdm.entity.MdmDomain;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 主数据域 DAO
 *
 * @author MDM Team
 */
@Mapper
public interface MdmDomainDao {

    List<MdmDomain> findAllDomains(@Param("keyword") String keyword);

    MdmDomain findDomainById(@Param("id") Long id);

    MdmDomain findDomainByCode(@Param("domainCode") String domainCode);

    void insertDomain(MdmDomain domain);

    void updateDomain(MdmDomain domain);

    void deleteDomain(@Param("id") Long id);

    List<MdmAttributeDef> findAttributesByDomainId(@Param("domainId") Long domainId);

    MdmAttributeDef findAttributeById(@Param("id") Long id);

    void insertAttribute(MdmAttributeDef attr);

    void updateAttribute(MdmAttributeDef attr);

    void deleteAttribute(@Param("id") Long id);

    void updateAttributeSort(@Param("id") Long id, @Param("sortOrder") Integer sortOrder);

    MdmCodeRule findCodeRuleByDomainId(@Param("domainId") Long domainId);

    void insertCodeRule(MdmCodeRule rule);

    void updateCodeRule(MdmCodeRule rule);

    long incrementSeqForUpdate(@Param("ruleId") Long ruleId);

    int countRecordsByDomainId(@Param("domainId") Long domainId);
}
