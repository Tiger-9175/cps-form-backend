package avicit.form.datagovernance.dao;


import avicit.form.datagovernance.entity.QualityFixOrder;
import avicit.form.datagovernance.entity.QualityFixScript;
import avicit.form.datagovernance.entity.QualityIssueLog;
import avicit.form.datagovernance.entity.QualityOwnerDeptMap;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 整改闭环数据访问接口（P2）
 *
 * <p>覆盖 4 张表的读写：流转日志 / L1 脚本 / L2 工单 / 库责任映射。
 * 这四者同属"问题整改闭环"这一限界上下文，因此聚合在一个 DAO 中，
 * 避免为强关联的表各自建立碎片的 DAO。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@Mapper
public interface QualityFixDao {

    // ==================== 一、流转日志 ====================

    /**
     * 写入一条流转/整改日志。
     *
     * @param log 日志实体（ID 由序列回写）
     * @return 影响行数
     */
    int insertLog(QualityIssueLog log);

    /**
     * 按问题 ID 查询流转日志（倒序，用于详情页时间线）。
     *
     * @param issueId 问题 ID
     * @param limit   返回条数上限
     * @return 日志列表
     */
    List<QualityIssueLog> findLogsByIssueId(@Param("issueId") Long issueId, @Param("limit") int limit);

    /**
     * 按问题族查询流转日志。
     *
     * @param issueGroupId 问题族编号
     * @param limit        返回条数上限
     * @return 日志列表
     */
    List<QualityIssueLog> findLogsByGroup(@Param("issueGroupId") String issueGroupId, @Param("limit") int limit);

    // ==================== 二、责任人解析（派单兜底） ====================

    /**
     * 三层兜底解析责任人。
     *
     * <p>优先级：{@code DG_TABLE_BUSINESS_META}（按表名）→ {@code QUALITY_OWNER_DEPT_MAP}（按库）。
     * 都解析不到时返回空列表，由调用方标记为 UNASSIGNED。</p>
     *
     * <p>注：{@code ASSET_OWNERSHIP} 层因缺少"表 → 业务对象"映射且当前为空，暂未纳入 SQL，
     * 作为后续扩展层保留。</p>
     *
     * @param ownerName 库名
     * @param tableName 表名
     * @return 单元素列表：source / deptName / assignee；无匹配时为空列表
     */
    List<Map<String, Object>> resolveAssignee(@Param("ownerName") String ownerName,
                                              @Param("tableName") String tableName);

    /**
     * 查询库责任映射清单。
     *
     * @param enabledOnly 是否只取启用项
     * @return 映射列表
     */
    List<QualityOwnerDeptMap> findOwnerDeptMaps(@Param("enabledOnly") boolean enabledOnly);

    /**
     * 更新库责任映射。
     *
     * @param map 映射实体（需含 id）
     * @return 影响行数
     */
    int updateOwnerDeptMap(QualityOwnerDeptMap map);

    // ==================== 三、L0 自动定级 ====================

    /**
     * 查询待定级的问题族（OPEN 状态、按问题族聚合）。
     *
     * @return 族列表：issueGroupId / rootCauseKey / tableOwner / issueType / cnt
     */
    List<Map<String, Object>> findTriageTargets();

    /**
     * 按问题族批量更新状态（仅限 OPEN 的问题，避免覆盖已处理的问题）。
     *
     * @param issueGroupId 问题族编号
     * @param status       目标状态
     * @return 影响行数
     */
    int updateGroupStatusIfOpen(@Param("issueGroupId") String issueGroupId,
                                @Param("status") String status);

    /**
     * 按问题族回填责任部门与责任人。
     *
     * @param issueGroupId 问题族编号
     * @param ownerDept    责任部门
     * @param assignee     责任人
     * @return 影响行数
     */
    int updateGroupAssignee(@Param("issueGroupId") String issueGroupId,
                            @Param("ownerDept") String ownerDept,
                            @Param("assignee") String assignee);

    // ==================== 四、L1 脚本 ====================

    /**
     * 新增整改脚本。
     *
     * @param script 脚本实体（ID 由序列回写）
     * @return 影响行数
     */
    int insertScript(QualityFixScript script);

    /**
     * 分页查询整改脚本。
     *
     * @param query 查询条件（status / keyword / pageNum / pageSize）
     * @return 脚本列表
     */
    List<QualityFixScript> selectScriptPage(QualityFixScript query);

    /**
     * 统计整改脚本总数。
     *
     * @param query 查询条件
     * @return 总条数
     */
    int countScript(QualityFixScript query);

    /**
     * 按主键查询脚本。
     *
     * @param id 主键
     * @return 脚本，不存在时返回 null
     */
    QualityFixScript findScriptById(@Param("id") Long id);

    /**
     * 审批脚本（通过/驳回）。
     *
     * @param id       主键
     * @param status   APPROVED / REJECTED
     * @param approver 审批人
     * @param remark   审批意见
     * @return 影响行数
     */
    int approveScript(@Param("id") Long id,
                      @Param("status") String status,
                      @Param("approver") String approver,
                      @Param("remark") String remark);

    /**
     * 回写脚本执行结果。
     *
     * @param id       主键
     * @param status   EXECUTED / FAILED
     * @param executor 执行人
     * @param result   执行结果描述
     * @return 影响行数
     */
    int finishScriptExecution(@Param("id") Long id,
                              @Param("status") String status,
                              @Param("executor") String executor,
                              @Param("result") String result);

    /**
     * 按状态统计脚本数量（供概览）。
     *
     * @return 分组统计：status / cnt
     */
    List<Map<String, Object>> countScriptByStatus();

    // ==================== 五、L2 工单 ====================

    /**
     * 新增整改工单。
     *
     * @param order 工单实体（ID 由序列回写）
     * @return 影响行数
     */
    int insertOrder(QualityFixOrder order);

    /**
     * 分页查询整改工单。
     *
     * @param query 查询条件（status / keyword / dueFilter / pageNum / pageSize）
     * @return 工单列表
     */
    List<QualityFixOrder> selectOrderPage(QualityFixOrder query);

    /**
     * 统计整改工单总数。
     *
     * @param query 查询条件
     * @return 总条数
     */
    int countOrder(QualityFixOrder query);

    /**
     * 按主键查询工单。
     *
     * @param id 主键
     * @return 工单，不存在时返回 null
     */
    QualityFixOrder findOrderById(@Param("id") Long id);

    /**
     * 回写工单整改反馈。
     *
     * @param id         主键
     * @param feedback   反馈内容
     * @param feedbackBy 反馈人
     * @return 影响行数
     */
    int feedbackOrder(@Param("id") Long id,
                      @Param("feedback") String feedback,
                      @Param("feedbackBy") String feedbackBy);

    /**
     * 回写工单复检结果并关闭/退回。
     *
     * @param id           主键
     * @param status       CLOSED（复检通过）/ ASSIGNED（复检不通过退回）
     * @param verifyResult 复检说明
     * @param verifyBy     复检人
     * @return 影响行数
     */
    int verifyOrder(@Param("id") Long id,
                    @Param("status") String status,
                    @Param("verifyResult") String verifyResult,
                    @Param("verifyBy") String verifyBy);

    /**
     * 按状态统计工单数量（含超期数，供概览）。
     *
     * @return 分组统计：status / cnt / overdue
     */
    List<Map<String, Object>> countOrderByStatus();

    // ==================== 六、问题联动 ====================

    /**
     * 按 ID 批量查询问题（取表名/字段/类型等，用于生成脚本与工单）。
     *
     * @param ids 问题 ID 列表
     * @return 问题列表（精简字段）
     */
    List<Map<String, Object>> findIssuesByIds(@Param("ids") List<Long> ids);

    /**
     * 按问题族键查询族内「未闭环」的问题 ID（C2：问题族一键整改）。
     *
     * <p>只返回非终态问题（排除 CLOSED / IGNORED / FALSE_POSITIVE / ACCEPTED_RISK），
     * 避免对已处理的问题重复生成脚本或重复派单。</p>
     *
     * @param familyKey 问题族键（ROOT_CAUSE_KEY，如 {@code ORPHAN_TABLE@CPS_MDS}）
     * @return 问题 ID 列表（升序）
     */
    List<Long> findIssueIdsByFamilyKey(@Param("familyKey") String familyKey);

    /**
     * 更新单个问题的状态与责任人。
     *
     * @param issueId   问题 ID
     * @param status    目标状态，可为空（不更新）
     * @param assignee  责任人，可为空（不更新）
     * @param ownerDept 责任部门，可为空（不更新）
     * @return 影响行数
     */
    int updateIssue(@Param("issueId") Long issueId,
                    @Param("status") String status,
                    @Param("assignee") String assignee,
                    @Param("ownerDept") String ownerDept);

    /**
     * 复检前置查询：返回问题类型/表/字段，供检查引擎复算。
     *
     * @param issueId 问题 ID
     * @return 问题基本信息，不存在时返回 null
     */
    Map<String, Object> findIssueForRecheck(@Param("issueId") Long issueId);
}
