package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.AssetApproval;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 资产审批数据访问接口 (ASSET_APPROVAL)
 *
 * <p>记录资产发布/变更/下线等操作的审批流程单据，含申请人、审批人、审批节点与状态等信息。
 * 支持全量查询、待办查询（按审批人）、按申请人查询、按ID查询、新建/更新审批单、分页查询。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Mapper
public interface AssetApprovalDao {

    /**
     * 查询所有资产审批单
     * @return 审批单列表
     */
    List<AssetApproval> findAll();

    /**
     * 查询指定审批人的待办审批单（状态为 pending）
     * @param approverUserId 审批人用户ID
     * @return 待办审批单列表
     */
    List<AssetApproval> findTodo(@Param("approverUserId") Long approverUserId);

    /**
     * 查询指定申请人提交的审批单
     * @param applicantUserId 申请人用户ID
     * @return 审批单列表
     */
    List<AssetApproval> findByApplicant(@Param("applicantUserId") Long applicantUserId);

    /**
     * 根据ID查询审批单详情
     * @param id 审批单ID
     * @return 审批单信息
     */
    AssetApproval findById(@Param("id") Long id);

    /**
     * 新建资产审批单
     * @param params 参数 map，主键通过 selectKey 回写到 params 的 "id" 键
     */
    void insert(Map<String, Object> params);

    /**
     * 更新资产审批单（审批操作、状态流转，仅更新非空字段）
     * @param params 参数 map，必须包含 id
     */
    void update(Map<String, Object> params);

    /**
     * 分页查询资产审批单
     * @param offset 偏移量（null 时不分页）
     * @param pageSize 每页条数
     * @param condition 条件 map
     * @return 审批单分页列表
     */
    List<AssetApproval> selectPage(@Param("offset") Integer offset,
                                   @Param("pageSize") Integer pageSize,
                                   @Param("condition") Map<String, Object> condition);

    /**
     * 统计符合条件的资产审批单总数
     * @param condition 条件 map
     * @return 总记录数
     */
    int selectCount(@Param("condition") Map<String, Object> condition);
}
