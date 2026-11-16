package avicit.form.datagovernance.dao;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 血缘影响分析数据访问接口
 * 提供数据血缘的上下游追踪和影响分析功能，使用递归CTE实现多级血缘查询
 */
@Mapper
public interface LineageDao {

    /**
     * 查询所有已审批通过的关系
     * @return 已审批的关系列表
     */
    List<Map<String, Object>> findApprovedRelations();

    /**
     * 下游血缘追踪（递归CTE）
     * @param tableName 表名
     * @param maxDepth 最大追踪深度
     * @return 下游血缘列表
     */
    List<Map<String, Object>> findDownstreamLineage(
            @Param("tableName") String tableName,
            @Param("maxDepth") int maxDepth);

    /**
     * 上游血缘溯源（递归CTE）
     * @param tableName 表名
     * @param maxDepth 最大溯源深度
     * @return 上游血缘列表
     */
    List<Map<String, Object>> findUpstreamLineage(
            @Param("tableName") String tableName,
            @Param("maxDepth") int maxDepth);

    /**
     * 下游路径列表
     * @param tableName 表名
     * @param maxDepth 最大追踪深度
     * @return 下游路径列表
     */
    List<Map<String, Object>> findDownstreamPaths(
            @Param("tableName") String tableName,
            @Param("maxDepth") int maxDepth);

    /**
     * 上游路径列表
     * @param tableName 表名
     * @param maxDepth 最大溯源深度
     * @return 上游路径列表
     */
    List<Map<String, Object>> findUpstreamPaths(
            @Param("tableName") String tableName,
            @Param("maxDepth") int maxDepth);

    /**
     * 查询所有已审批通过的关系，并附带最近一次抽样验证的匹配率和抽样时间
     * @return 增强的关系列表（含 matchRate、lastSampled、isVerified）
     */
    List<Map<String, Object>> findApprovedRelationsWithConfidence();
}
