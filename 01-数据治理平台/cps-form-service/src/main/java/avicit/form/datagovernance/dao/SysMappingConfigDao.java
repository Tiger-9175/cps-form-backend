package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.SysMappingConfig;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 映射配置 DAO
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
@Repository
public interface SysMappingConfigDao {

    SysMappingConfig findById(@Param("id") Long id);

    List<SysMappingConfig> findByLocalTable(@Param("localTable") String localTable);

    List<SysMappingConfig> findByExtSystem(@Param("extSystem") String extSystem);

    List<SysMappingConfig> findAll(@Param("status") String status);

    int insert(SysMappingConfig config);

    int update(SysMappingConfig config);

    int updateSyncStatus(@Param("id") Long id, @Param("lastSyncTime") java.util.Date lastSyncTime,
                         @Param("lastSyncStatus") String lastSyncStatus);

    int deleteById(@Param("id") Long id);
}
