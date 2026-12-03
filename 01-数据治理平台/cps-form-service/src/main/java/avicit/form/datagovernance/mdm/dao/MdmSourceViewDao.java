package avicit.form.datagovernance.mdm.dao;


import avicit.form.datagovernance.mdm.entity.MdmFieldMapping;
import avicit.form.datagovernance.mdm.entity.MdmMappingVersion;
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

    // ==================== 字段映射版本（2026-12-03）====================

    /**
     * 写入一条字段映射版本记录。
     *
     * @param version 版本快照（含完整映射 JSON）
     */
    void insertMappingVersion(MdmMappingVersion version);

    /**
     * 查某视图的全部映射版本，按版次倒序。
     *
     * @param sourceViewId 来源视图 ID
     * @return 版本列表（不含 mappingsJson，避免列表接口返回大量 CLOB）
     */
    List<MdmMappingVersion> findMappingVersionsByViewId(@Param("sourceViewId") Long sourceViewId);

    /**
     * 查某视图指定版次的完整映射配置（含 mappingsJson）。
     *
     * @param sourceViewId 来源视图 ID
     * @param versionNo    版次号
     * @return 版本快照，不存在返回 null
     */
    MdmMappingVersion findMappingVersion(@Param("sourceViewId") Long sourceViewId,
                                        @Param("versionNo") Integer versionNo);

    /**
     * 取某视图当前最大版次号（无记录时返回 null）。
     *
     * @param sourceViewId 来源视图 ID
     * @return 最大版次号
     */
    Integer findMaxMappingVersionNo(@Param("sourceViewId") Long sourceViewId);

    /**
     * 只更新视图的当前映射版本号。
     *
     * <p>为什么不复用 {@code updateSourceView}：那条语句是全量赋值
     * （VIEW_NAME / SOURCE_SQL 等无 &lt;if&gt; 保护），只传 id + 版本号会把其他字段清空。</p>
     *
     * @param id             视图 ID
     * @param mappingVersion 目标版本号
     * @return 受影响行数
     */
    int updateMappingVersion(@Param("id") Long id,
                             @Param("mappingVersion") Integer mappingVersion);
}
