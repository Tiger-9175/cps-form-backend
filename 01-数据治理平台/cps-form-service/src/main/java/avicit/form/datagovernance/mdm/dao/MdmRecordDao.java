package avicit.form.datagovernance.mdm.dao;


import avicit.form.datagovernance.mdm.entity.MdmMergeLog;
import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.entity.MdmRecordVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 主数据记录 DAO
 *
 * @author MDM Team
 */
@Mapper
public interface MdmRecordDao {

    List<MdmRecord> findRecords(@Param("domainId") Long domainId,
                                @Param("keyword") String keyword,
                                @Param("status") String status,
                                @Param("mappingVersion") Integer mappingVersion);

    MdmRecord findRecordById(@Param("id") Long id);

    MdmRecord findRecordByCode(@Param("recordCode") String recordCode);

    List<MdmRecord> findGoldenRecordsByDomain(@Param("domainId") Long domainId);

    void insertRecord(MdmRecord record);

    void updateRecord(MdmRecord record);

    void markGolden(@Param("id") Long id);

    void markNotGoldenByDomain(@Param("domainId") Long domainId);

    void deleteRecord(@Param("id") Long id);

    List<MdmRecordVersion> findVersionsByRecordId(@Param("recordId") Long recordId);

    void insertVersion(MdmRecordVersion version);

    List<MdmMergeLog> findMergeLogsByRecordId(@Param("recordId") Long recordId);

    void insertMergeLog(MdmMergeLog log);

    int countGoldenRecordsByDomain(@Param("domainId") Long domainId);

    int countAllRecordsByDomain(@Param("domainId") Long domainId);

    /**
     * 标记记录已被合并（软删除，2026-11-23）。
     *
     * <p>合并时不再物理删除源记录，改为写 MERGED_INTO 指向黄金记录，
     * 使合并可追溯、可拆分。常规列表查询已过滤 MERGED_INTO 非空的行。</p>
     *
     * @param recordId 被合并的源记录 ID
     * @param targetId 黄金记录 ID
     * @return 受影响行数
     */
    int markMerged(@Param("recordId") Long recordId, @Param("targetId") Long targetId);

    /**
     * 按历史字段映射版次查快照中的记录（2026-12-03）。
     *
     * <p>主表只留当前版次；被更高版次重采后，旧版内容只存在于
     * {@code DG_MDM_RECORD_VERSION} 的 COLLECT_UPDATE 快照里。
     * 本方法取「每条记录在该版次下的最后一条快照」，用于「等于某版」的历史查询。</p>
     *
     * @param domainId       主数据域（可空，空则跨域）
     * @param mappingVersion 目标映射版次
     * @return 还原后的记录列表
     */
    List<MdmRecord> findRecordsFromSnapshot(@Param("domainId") Long domainId,
                                           @Param("mappingVersion") Integer mappingVersion);
}
