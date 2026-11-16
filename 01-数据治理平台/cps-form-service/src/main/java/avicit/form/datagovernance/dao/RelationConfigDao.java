package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.RelationConfig;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 表关系配置数据访问接口
 */
@Mapper
public interface RelationConfigDao {

    /** 新增单条关系配置 */
    void insert(RelationConfig entity);

    /** 查询所有关系配置 */
    List<RelationConfig> selectAll();

    /** 按子表名查询关系配置（排除已删除状态） */
    @DS("lcqd")
    List<RelationConfig> selectByChildTable(@Param("childTable") String childTable);

    /** 按状态查询关系配置 */
    List<RelationConfig> selectByStatus(@Param("status") String status);

    /** 按 ID 查询关系配置详情 */
    RelationConfig selectById(@Param("id") Long id);

    /** 按子表+父表+字段组合查询（重复检查） */
    List<RelationConfig> selectByChildParent(@Param("childTable") String childTable, @Param("childColumn") String childColumn,
                                             @Param("parentTable") String parentTable, @Param("parentColumn") String parentColumn);

    /** 更新关系状态 */
    void updateStatus(@Param("ID") Long id, @Param("status") String status);

    /** 更新关系类型和描述 */
    void update(RelationConfig entity);

    /** 更新置信度 */
    void updateConfidence(@Param("ID") Long id, @Param("confidence") Double confidence);

    /** 批量插入 */
    void batchInsert(@Param("list") List<RelationConfig> list);

    /** 批量软删除 */
    void batchSoftDelete(@Param("ids") List<Long> ids);

    /** 批量恢复 */
    void batchRestore(@Param("ids") List<Long> ids);

    /** 批量审批通过 */
    void batchApprove(@Param("ids") List<Long> ids);

    /** 批量拒绝 */
    void batchReject(@Param("ids") List<Long> ids);

    /** 统计指定表的已审批关系数量 */
    int countApprovedByTable(@Param("tableName") String tableName);

    /** 按当前状态批量更新状态 */
    void batchUpdateStatusByCurrentStatus(@Param("currentStatus") String currentStatus, @Param("newStatus") String newStatus, @Param("ids") List<Long> ids);

    /** SQL 层分页查询（状态 + 关键词） */
    List<RelationConfig> selectPage(RelationConfig entity);

    /** SQL 层总数统计 */
    int countByParams(RelationConfig entity);

    /** 待审查关系分页查询 */
    List<RelationConfig> selectPendingReviewPage(RelationConfig entity);

    /** 待审查关系总数统计 */
    int countPendingReview(RelationConfig entity);

    // ====== 兼容 Service 层独立参数调用的默认方法 ======

    /** 兼容: Service 用独立参数查询待审查分页 */
    default List<RelationConfig> selectPendingReviewPage(String keyword, String status, int offset, int pageSize) {
        RelationConfig entity = new RelationConfig();
        entity.setKeyword(keyword);
        entity.setStatus(status);
        entity.setOffset(offset);
        entity.setPageSize(pageSize);
        return selectPendingReviewPage(entity);
    }

    /** 兼容: Service 用独立参数统计待审查数量 */
    default int countPendingReview(String keyword, String status) {
        RelationConfig entity = new RelationConfig();
        entity.setKeyword(keyword);
        entity.setStatus(status);
        return countPendingReview(entity);
    }

    // ======================== [GovernanceScore] 评分专用统计 ========================

    /**
     * [GovernanceScore] 统计指定表列表中至少有一条关系配置的表数量（去重）。
     * 包含作为子表或父表任一角色，排除 STATUS='DELETED'。
     * @param tables 表名列表
     * @return 有关系的表数量
     */
    int countTablesWithAnyRelation(@Param("tables") List<String> tables);

    /**
     * [GovernanceScore] 统计指定表列表中已审批关系的数量。
     * 仅统计 STATUS='APPROVED' 的关系。
     * @param tables 表名列表
     * @return 已审批关系数
     */
    int countApprovedRelationsByTables(@Param("tables") List<String> tables);

    /**
     * [GovernanceScore] 统计指定表列表中的关系总数（不限状态，排除 DELETED）。
     * @param tables 表名列表
     * @return 关系总数
     */
    int countTotalRelationsByTables(@Param("tables") List<String> tables);
}
