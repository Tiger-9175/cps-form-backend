package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.ClassificationAuditLog;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

/**
 * 审计日志 DAO 接口 (CLASSIFICATION_AUDIT_LOG)
 */
@Mapper
public interface ClassificationAuditLogDao {

    /** 查询所有审计日志，按时间倒序 */
    List<ClassificationAuditLog> findAll();

    /** 按目标类型和ID查询 */
    List<ClassificationAuditLog> findByTarget(String targetType, Long targetId);

    /** 按表名查询 */
    List<ClassificationAuditLog> findByTableName(String tableName);

    /** 按操作类型查询 */
    List<ClassificationAuditLog> findByOperationType(String operationType);

    /** 按时间范围查询 */
    List<ClassificationAuditLog> findByTimeRange(String startTime, String endTime);

    /** 根据ID查询 */
    ClassificationAuditLog findById(Long id);

    /** 新增审计日志 */
    int insert(ClassificationAuditLog log);

    /** 批量新增 */
    int batchInsert(List<ClassificationAuditLog> logs);
}
