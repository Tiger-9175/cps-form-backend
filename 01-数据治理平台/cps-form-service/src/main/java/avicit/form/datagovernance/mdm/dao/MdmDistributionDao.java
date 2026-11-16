package avicit.form.datagovernance.mdm.dao;


import avicit.form.datagovernance.mdm.entity.MdmDistributionConfig;
import avicit.form.datagovernance.mdm.entity.MdmDistributionLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 分发管理 DAO
 *
 * @author MDM Team
 */
@Mapper
public interface MdmDistributionDao {

    List<MdmDistributionConfig> findConfigsByDomainId(@Param("domainId") Long domainId);

    MdmDistributionConfig findConfigById(@Param("id") Long id);

    void insertConfig(MdmDistributionConfig config);

    void updateConfig(MdmDistributionConfig config);

    void deleteConfig(@Param("id") Long id);

    void insertDistLog(MdmDistributionLog log);

    List<MdmDistributionLog> findDistLogs(@Param("configId") Long configId, @Param("recordId") Long recordId);

    MdmDistributionLog findDistLogById(@Param("id") Long id);

    void updateDistLogRetry(MdmDistributionLog log);
}
