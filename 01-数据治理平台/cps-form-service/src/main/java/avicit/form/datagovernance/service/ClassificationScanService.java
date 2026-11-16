package avicit.form.datagovernance.service;

import avicit.form.datagovernance.annotation.AuditLog;
import avicit.form.datagovernance.dao.ClassificationScanTaskDao;
import avicit.form.datagovernance.dao.ClassificationScanResultDao;
import avicit.form.datagovernance.entity.ClassificationScanTask;
import avicit.form.datagovernance.entity.ClassificationScanResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 分类分级扫描服务 (CLASSIFICATION_SCAN_TASK + CLASSIFICATION_SCAN_RESULT)
 * 管理扫描任务生命周期和结果确认
 *
 * @author datagovernance Team
 */
@Service
@DS("lcqd")
public class ClassificationScanService {

    @Autowired
    private ClassificationScanTaskDao scanTaskDao;

    @Autowired
    private ClassificationScanResultDao scanResultDao;

    // ============ 扫描任务 ============

    /** 查询所有扫描任务 */
    public List<ClassificationScanTask> findAllTasks() {
        return scanTaskDao.findAll();
    }

    /** 根据ID查询扫描任务 */
    public ClassificationScanTask findTaskById(Long id) {
        return scanTaskDao.findById(id);
    }

    /** 查询运行中的任务 */
    public List<ClassificationScanTask> findRunningTasks() {
        return scanTaskDao.findRunning();
    }

    /** 新增扫描任务 */
    public void insertTask(ClassificationScanTask task) {
        scanTaskDao.insert(task);
    }

    /** 更新任务状态 */
    public void updateTaskStatus(Long id, String status) {
        scanTaskDao.updateStatus(id, status);
    }

    /** 更新扫描进度 */
    public void updateTaskProgress(Long id, Integer scannedTables, Integer matchedColumns) {
        scanTaskDao.updateProgress(id, scannedTables, matchedColumns);
    }

    /** 更新任务完成 */
    public void completeTask(Long id, Integer scannedTables, Integer matchedColumns, String endTime) {
        scanTaskDao.updateCompleted(id, "COMPLETED", scannedTables, matchedColumns, endTime);
    }

    /** 记录任务错误 */
    public void failTask(Long id, String errorMsg, String endTime) {
        scanTaskDao.updateError(id, errorMsg, endTime);
    }

    /** 删除扫描任务及关联结果 */
    public boolean deleteTask(Long id) {
        scanResultDao.deleteByTaskId(id);
        scanTaskDao.delete(id);
        return true;
    }

    // ============ 扫描结果 ============

    /** 按任务ID查询扫描结果 */
    public List<ClassificationScanResult> findResultsByTaskId(Long taskId) {
        return scanResultDao.findByTaskId(taskId);
    }

    /** 按任务ID + 确认状态查询扫描结果 */
    public List<ClassificationScanResult> findResultsByTaskIdAndStatus(Long taskId, String confirmStatus) {
        return scanResultDao.findByTaskIdAndStatus(taskId, confirmStatus);
    }

    /** 根据ID查询扫描结果 */
    public ClassificationScanResult findResultById(Long id) {
        return scanResultDao.findById(id);
    }

    /** 批量新增扫描结果 */
    public void batchInsertResults(List<ClassificationScanResult> results) {
        if (results != null && !results.isEmpty()) {
            scanResultDao.batchInsert(results);
        }
    }

    /** 确认扫描结果 */
    @AuditLog(operationType = "UPDATE", tableName = "", detail = "确认扫描结果")
    public void confirmResult(Long id, String confirmStatus, String confirmedBy,
                              String confirmedGrade, Long confirmedCategoryId) {
        scanResultDao.confirm(id, confirmStatus, confirmedBy, confirmedGrade, confirmedCategoryId);
    }

    /** 批量确认扫描结果 */
    public void batchConfirmResults(List<Long> ids, String confirmStatus, String confirmedBy,
                                    String confirmedGrade, Long confirmedCategoryId) {
        scanResultDao.batchConfirm(ids, confirmStatus, confirmedBy, confirmedGrade, confirmedCategoryId);
    }
}
