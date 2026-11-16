package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ClassificationScanResult;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 扫描结果 DAO 接口 (CLASSIFICATION_SCAN_RESULT)
 */
@Mapper
public interface ClassificationScanResultDao {

    /** 按任务ID查询所有扫描结果 */
    List<ClassificationScanResult> findByTaskId(Long taskId);

    /** 按任务ID + 确认状态查询 */
    List<ClassificationScanResult> findByTaskIdAndStatus(Long taskId, String confirmStatus);

    /** 根据ID查询 */
    ClassificationScanResult findById(Long id);

    /** 批量新增扫描结果 */
    int batchInsert(List<ClassificationScanResult> results);

    /** 确认扫描结果（应用或忽略） */
    int confirm(Long id, String confirmStatus, String confirmedBy,
                String confirmedGrade, Long confirmedCategoryId);

    /** 批量确认 */
    int batchConfirm(List<Long> ids, String confirmStatus, String confirmedBy,
                     String confirmedGrade, Long confirmedCategoryId);

    /** 按任务ID删除扫描结果 */
    int deleteByTaskId(Long taskId);

    // ======================== [GovernanceScore] 评分专用统计 ========================

    /**
     * [GovernanceScore] 统计指定表列表中已完成字段分级的数量。
     * TABLE: CLASSIFICATION_SCAN_RESULT，统计所有非空 GRADE 的字段。
     * @param tables 表名列表
     * @return 已分级字段数
     */
    int countClassifiedFieldsByTables(@Param("tables") List<String> tables);

    /**
     * [GovernanceScore] 统计指定表列表中已完成 4 级及以上分级的字段数量。
     * 分级完整度子指标：4 级（敏感）+ 5 级（高度敏感）。
     * @param tables 表名列表
     * @return 高等级分级字段数
     */
    int countHighLevelFieldsByTables(@Param("tables") List<String> tables);
}
