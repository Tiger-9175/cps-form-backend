package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ClassificationScanTask;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

/**
 * 扫描任务 DAO 接口 (CLASSIFICATION_SCAN_TASK)
 */
@Mapper
public interface ClassificationScanTaskDao {

    /** 查询所有扫描任务，按创建时间倒序 */
    List<ClassificationScanTask> findAll();

    /** 根据ID查询 */
    ClassificationScanTask findById(Long id);

    /** 查询运行中的任务 */
    List<ClassificationScanTask> findRunning();

    /** 新增扫描任务 */
    int insert(ClassificationScanTask task);

    /** 更新扫描任务状态 */
    int updateStatus(Long id, String status);

    /** 更新总表数（扫描开始时统计） */
    int updateTotalTables(Long id, Integer totalTables);

    /** 更新扫描进度 */
    int updateProgress(Long id, Integer scannedTables, Integer matchedColumns);

    /** 更新任务完成信息 */
    int updateCompleted(Long id, String status, Integer scannedTables,
                        Integer matchedColumns, String endTime);

    /** 记录任务错误 */
    int updateError(Long id, String errorMsg, String endTime);

    /** 删除扫描任务 */
    int delete(Long id);
}
