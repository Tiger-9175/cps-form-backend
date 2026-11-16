package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 审计日志数据访问接口
 * 对应AUDIT_LOG表（或复用REVIEW_RECORD表记录审计操作）
 * 记录关系配置的增删改查审计轨迹
 */
@Mapper
public interface AuditLogDao {

    /**
     * 插入审计日志
     * @param params 包含relationId, action, description, operator, operateTime等参数
     */
    void insertAuditLog(Map<String, Object> params);

    /**
     * 分页查询审查历史记录（关联TABLE_RELATION_CONFIG获取子表/主表/字段信息）
     */
    List<Map<String, Object>> selectReviewHistoryByPage(@Param("action") String action,
                                                        @Param("keyword") String keyword,
                                                        @Param("startRow") int startRow,
                                                        @Param("endRow") int endRow);

    /**
     * 审查历史记录总数
     */
    int selectReviewHistoryCount(@Param("action") String action,
                                 @Param("keyword") String keyword);
}
