package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.entity.MdmRecordVersion;
import avicit.form.datagovernance.mdm.entity.MdmMergeLog;

import java.util.List;
import java.util.Map;

/**
 * MDM 主数据记录 Service 接口。
 * <p>
 * 负责主数据记录的 CRUD、状态变更、批量导入导出、黄金记录标记、
 * 重复检测、合并、版本历史及分发管理。
 * </p>
 *
 * @author OracleTrac Team
 * @since V4.0.0
 */
public interface MdmRecordService {

    /**
     * 分页查询主数据记录列表。
     */
    List<MdmRecord> listRecords(Long domainId, String keyword, String status);

    /**
     * 根据ID获取主数据记录。
     */
    MdmRecord getRecordById(Long id);

    /**
     * 根据记录编码获取主数据记录。
     */
    MdmRecord getRecordByCode(String recordCode);

    /**
     * 创建主数据记录。
     */
    MdmRecord createRecord(MdmRecord record);

    /**
     * 更新主数据记录（并写入版本快照）。
     */
    MdmRecord updateRecord(MdmRecord record);

    /**
     * 删除主数据记录。
     */
    void deleteRecord(Long id);

    /**
     * 变更记录状态。
     */
    void changeStatus(Long id, String status);

    /**
     * 批量导入记录。
     *
     * @return 导入统计 {totalRows, successCount, skippedCount, failedCount, failedList}
     */
    Map<String, Object> batchImport(Long domainId, List<Map<String, Object>> rows, String operator);

    /**
     * 导出记录。
     *
     * @return 导出结果 {format, records/content, rowCount, fileName}
     */
    Map<String, Object> exportRecords(Long domainId, String keyword, String status, String format);

    /**
     * 标记当前记录为黄金记录，同时将同域下其他记录设为非黄金。
     */
    void markAsGolden(Long id);

    /**
     * 查询重复记录。
     *
     * @return 重复识别结果 {hasDuplicates, totalCount, exactMatches, fuzzyMatches, customMatches}
     */
    Map<String, Object> findDuplicates(Long recordId);

    /**
     * 查询指定域下的所有黄金记录。
     */
    List<MdmRecord> findGoldenRecords(Long domainId);

    /**
     * 合并源记录到目标记录（目标成为黄金记录，源记录被删除）。
     */
    void mergeRecords(Map<String, Object> params);

    /**
     * 获取记录的版本变更历史。
     */
    List<MdmRecordVersion> getVersionHistory(Long recordId);

    /**
     * 回滚记录到指定版本。
     */
    void rollbackToVersion(Long recordId, Integer targetVersion);

    /**
     * 获取记录的合并历史。
     */
    List<MdmMergeLog> getMergeHistory(Long recordId);

    /**
     * 分发记录到目标系统。
     */
    void distribute(Long recordId, String action);
}
