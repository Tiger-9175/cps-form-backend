package avicit.form.datagovernance.mdm.dao;


import avicit.form.datagovernance.mdm.entity.MdmFieldMapping;
import avicit.form.datagovernance.mdm.entity.MdmSourceView;
import avicit.form.datagovernance.mdm.entity.MdmSyncLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * 源视图管理 DAO
 *
 * @author MDM Team
 */
@Mapper
public interface MdmSourceViewDao {

    MdmSourceView findSourceViewById(@Param("id") Long id);

    List<MdmSourceView> findSourceViewByDomainId(@Param("domainId") Long domainId);

    List<MdmSourceView> findAllSourceViews();

    void insertSourceView(MdmSourceView view);

    void updateSourceView(MdmSourceView view);

    void deleteSourceView(@Param("id") Long id);

    void updateSyncStatus(MdmSourceView view);

    List<MdmFieldMapping> findMappingsByViewId(@Param("sourceViewId") Long sourceViewId);

    void deleteMappingsByViewId(@Param("sourceViewId") Long sourceViewId);

    void insertMapping(MdmFieldMapping mapping);

    void insertSyncLog(MdmSyncLog log);

    List<MdmSyncLog> findSyncLogsByViewId(@Param("sourceViewId") Long sourceViewId);

    List<LinkedHashMap<String, Object>> executeQueryLimited(@Param("sql") String sql, @Param("limit") int limit);

    List<LinkedHashMap<String, Object>> executeQuery(@Param("sql") String sql);
}
