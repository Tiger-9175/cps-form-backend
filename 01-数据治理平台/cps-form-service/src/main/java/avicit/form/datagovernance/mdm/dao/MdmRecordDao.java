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
                                @Param("status") String status);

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
}
