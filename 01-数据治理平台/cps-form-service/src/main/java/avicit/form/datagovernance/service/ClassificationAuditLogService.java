package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.ClassificationAuditLogDao;
import avicit.form.datagovernance.entity.ClassificationAuditLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 审计日志服务 (CLASSIFICATION_AUDIT_LOG)
 * 记录所有分类分级变更的完整审计轨迹
 *
 * @author datagovernance Team
 */
@Service
@DS("lcqd")
public class ClassificationAuditLogService {

    @Autowired
    private ClassificationAuditLogDao auditLogDao;

    /** 查询所有审计日志 */
    public List<ClassificationAuditLog> findAll() {
        return auditLogDao.findAll();
    }

    /** 按目标类型和ID查询 */
    public List<ClassificationAuditLog> findByTarget(String targetType, Long targetId) {
        return auditLogDao.findByTarget(targetType, targetId);
    }

    /** 按表名查询 */
    public List<ClassificationAuditLog> findByTableName(String tableName) {
        return auditLogDao.findByTableName(tableName);
    }

    /** 按操作类型查询 */
    public List<ClassificationAuditLog> findByOperationType(String operationType) {
        return auditLogDao.findByOperationType(operationType);
    }

    /** 按时间范围查询 */
    public List<ClassificationAuditLog> findByTimeRange(String startTime, String endTime) {
        return auditLogDao.findByTimeRange(startTime, endTime);
    }

    /** 根据ID查询 */
    public ClassificationAuditLog findById(Long id) {
        return auditLogDao.findById(id);
    }

    /** 新增审计日志 */
    public void insert(ClassificationAuditLog log) {
        auditLogDao.insert(log);
    }

    /** 批量新增审计日志 */
    public void batchInsert(List<ClassificationAuditLog> logs) {
        if (logs != null && !logs.isEmpty()) {
            auditLogDao.batchInsert(logs);
        }
    }
}
