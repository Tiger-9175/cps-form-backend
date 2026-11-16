package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.base.IService;
import avicit.form.datagovernance.dto.QualityIssueMarkFixedRequest;
import avicit.form.datagovernance.entity.QualityIssue;

import java.util.List;
import java.util.Map;

/**
 * 质量问题 Service 接口
 *
 * <p>继承 {@link IService}，自动获得通用 CRUD 契约；
 * 同时声明质量问题模块自定义的业务方法，包括分页查询、问题验证、
 * 状态变更、统计报表、批量处理等。</p>
 *
 * <p><b>设计说明</b>：本接口的方法签名保留 Map 入参/出参，是因为
 * 底层 SchemaMonitorDao 直接返回 Map（多表关联查询结果），
 * 在 DAO 层未完全 Entity 化之前，Service 层需保持兼容。
 * 待 P1 阶段 DAO 层迁移完成后，可逐步替换为强类型。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public interface IQualityIssueService extends IService<QualityIssue> {

    /**
     * 查询所有质量问题（Entity 列表）
     *
     * @return 质量问题列表
     */
    List<QualityIssue> findAllIssues();

    /**
     * 按状态查询质量问题
     *
     * @param status 状态（OPEN/FIXED/IGNORED）
     * @return 问题列表（Map 形式，兼容前端字段）
     */
    List<Map<String, Object>> findIssuesByStatus(String status);

    /**
     * 分页查询质量问题（Entity 参数）
     *
     * @param entity 查询参数（status/tableName/ruleName/pageNum/pageSize）
     * @return 问题列表（Map 形式）
     */
    List<Map<String, Object>> getQualityIssuesByPage(QualityIssue entity);

    /**
     * 统计问题数量
     *
     * @param entity 查询参数
     * @return 数量
     */
    int countIssues(QualityIssue entity);

    /**
     * 更新问题状态
     *
     * @param entity 包含 id 和 status
     */
    void resolveIssue(QualityIssue entity);

    /**
     * 根据 ID 查询问题详情
     *
     * @param id 问题 ID
     * @return 问题详情（Map 形式，含大写字段名兼容前端）
     */
    Map<String, Object> findIssueById(Long id);

    /**
     * 统计已审批的关系数量（用于外键缺失检查）
     *
     * @param tableName 表名
     * @param columnName 列名
     * @return 数量
     */
    int countApprovedRelation(String tableName, String columnName);

    /**
     * 统计任意已审批关系数量（表级）
     *
     * @param tableName 表名
     * @return 数量
     */
    int countAnyApprovedRelation(String tableName);

    /**
     * 批量更新问题状态
     *
     * @param ids 问题 ID 列表
     * @param status 目标状态
     */
    void batchResolveIssues(List<Long> ids, String status);

    /**
     * 分页查询问题列表（Controller 兼容方法）
     *
     * @param status 状态过滤
     * @param tableName 表名过滤
     * @param ruleName 规则名称过滤
     * @param issueType 问题类型过滤
     * @param tablespace 表空间过滤
     * @param keyword 关键字模糊匹配（表名）
     * @param rootCauseKey 根因键精确过滤（问题族，形如"问题类型@所属库"；问题族下钻用）
     * @param taskId 按检查任务过滤：该任务"最近命中"的问题（对应 LAST_TASK_ID；方案A 任务详情下钻用）
     * @param firstTaskId 按检查任务过滤：该任务"首次发现"的问题（对应 FIRST_TASK_ID；用于区分新增/复现）
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 问题列表
     */
    List<Map<String, Object>> listIssues(String status, String tableName, String ruleName,
                                         String issueType, String tablespace, String keyword,
                                         String rootCauseKey, Long taskId, Long firstTaskId,
                                         int pageNum, int pageSize);

    /**
     * 统计问题数量（Controller 兼容方法）
     *
     * @param status 状态过滤
     * @param tableName 表名过滤
     * @param ruleName 规则名称过滤
     * @param issueType 问题类型过滤
     * @param tablespace 表空间过滤
     * @param keyword 关键字模糊匹配（表名）
     * @param rootCauseKey 根因键精确过滤（问题族）
     * @param taskId 按"最近命中"的任务过滤（LAST_TASK_ID）
     * @param firstTaskId 按"首次发现"的任务过滤（FIRST_TASK_ID）
     * @return 数量
     */
    int countIssues(String status, String tableName, String ruleName,
                    String issueType, String tablespace, String keyword, String rootCauseKey,
                    Long taskId, Long firstTaskId);

    /**
     * 按表名分页查询问题
     *
     * @param tableName 表名
     * @param pageNum 页码
     * @param pageSize 每页条数
     * @return 问题列表
     */
    List<Map<String, Object>> listIssuesByTable(String tableName, int pageNum, int pageSize);

    /**
     * 按表名统计问题数量
     *
     * @param tableName 表名
     * @return 数量
     */
    int countIssuesByTable(String tableName);

    /**
     * 获取问题详情（Controller 兼容方法）
     *
     * @param id 问题 ID
     * @return 问题详情
     */
    Map<String, Object> getIssueDetail(Long id);

    /**
     * 验证问题修复
     *
     * <p>FIXED 状态会重新执行检查规则验证；IGNORED 状态直接通过。</p>
     *
     * @param id 问题 ID
     * @return 包含 verified（是否通过）和 reason（原因）的 Map
     */
    Map<String, Object> verifyIssueFix(Long id);

    /**
     * 标记问题为已修复
     *
     * @param id 问题 ID
     * @param body 请求体（保留扩展用）
     */
    void markAsFixed(Long id, Map<String, Object> body);

    /**
     * 标记问题为已修复（P3：DTO 重载，消除 Controller 层 DTO→Map 转换残留）
     *
     * <p>当前 Service 实现仅依赖 id，DTO 中的 fixSummary/fixedBy 字段供后续扩展使用。
     * 此重载方法内部委托给 {@link #markAsFixed(Long, Map)}，保留原 Map 方法以确保兼容性。</p>
     *
     * @param id      问题 ID
     * @param request 强类型 DTO 请求体（允许为 null）
     */
    void markAsFixed(Long id, QualityIssueMarkFixedRequest request);

    /**
     * 忽略问题
     *
     * @param id 问题 ID
     */
    void ignoreIssue(Long id);

    /**
     * 获取质量统计报表
     *
     * <p>返回问题汇总、类型分布、严重程度分布、规则分布、最近检查、周趋势。</p>
     *
     * @return 统计报表 Map
     */
    Map<String, Object> getQualityStats();

    /**
     * 查询问题族列表（P0-8 新增）。
     *
     * <p>按 ROOT_CAUSE_KEY（问题类型@所属库）聚合，返回每族的影响对象数、涉及表数、
     * 整改模式、严重度分布等，用于「质量问题」栏目的问题族视图，避免万级明细直接暴露。</p>
     *
     * @return 问题族列表，每项含 groupId / rootCauseKey / issueType / tableOwner /
     *         affectedCount / tableCount / fixMode / severity / sampleDescription
     */
    List<Map<String, Object>> listIssueFamilies();

    /**
     * 重算问题族归属（P0-8 新增）。
     *
     * <p>扫描全表，为 ROOT_CAUSE_KEY 为空的问题补全族键，并统一刷新
     * ISSUE_GROUP_ID（族编号）、AFFECTED_COUNT（族规模）、FIX_MODE（整改模式）。
     * 建议在每次质量检查执行完成后调用，使新发现的问题自动归族。</p>
     *
     * @return 刷新结果，含 familyCount（族数）、updated（更新行数）、families（族明细）
     */
    Map<String, Object> refreshIssueFamilies();

    /**
     * 计算数据质量分（拍板定案：按问题族加权扣分）。
     *
     * <p><b>算法</b>：{@code 质量分 = MAX(0, 100 - Σ_族 [权重 × (1 + log10(受影响对象数))])}</p>
     * <ul>
     *   <li>扣分按<b>问题族</b>而非按条：同一根因修一次即解决整族，避免万级明细把分数打到 0</li>
     *   <li>权重取族内最高严重级：HIGH=3 / MEDIUM=2 / LOW=1</li>
     *   <li>规模取对数：1 条与 1000 条的差别是"是否成规模"，而非线性放大</li>
     *   <li><b>已闭环的族不扣分</b>（族内问题全部处于 CLOSED/IGNORED/FALSE_POSITIVE/ACCEPTED_RISK），
     *       整改有效则分数回升</li>
     * </ul>
     *
     * @return 质量分结果：score / level / levelText / familyCount / totalIssues / openIssues /
     *         closedFamilies / families（各族权重与扣分明细）/ algorithm（算法说明）
     */
    Map<String, Object> getQualityScore();

    /**
     * 运营指标（B3）：质量维度覆盖 / 整改自动化占比 / 检查任务成功率。
     *
     * <p>质量维度口径（六维 + 量级扩展）：COMPLETENESS 完整性、VALIDITY 有效性、
     * CONSISTENCY 一致性、UNIQUENESS 唯一性、ACCURACY 准确性、TIMELINESS 时效性、VOLUME 量级。</p>
     *
     * <ul>
     *   <li><b>维度覆盖</b>：每个维度下的启用规则数与问题数；无启用规则的维度
     *       也返回（covered=false），用于暴露"尚未覆盖的质量维度"。
     *       维度由<b>规则类型派生</b>（规则表上没有维度列），映射见
     *       {@code QualityIssueServiceImpl.RULE_TYPE_DIMENSION}；
     *       未映射的类型单独放在 {@code unmappedRuleTypes} 里，不静默丢弃</li>
     *   <li><b>自动化占比</b>：整改模式为 L0（自动整改）/ L1（脚本待审）的问题占比</li>
     *   <li><b>任务成功率</b>：检查任务中 COMPLETED 占比</li>
     * </ul>
     *
     * @return dimensions / coveredDimensionCount / totalDimensionCount / unmappedRuleTypes /
     *         automation / taskSuccess
     */
    Map<String, Object> getOperationMetrics();

    /**
     * 获取状态机定义（P0-7 新增）。
     *
     * <p>返回全部受支持状态、中文名与流转表，供前端渲染状态选择器与流转确认提示，
     * 避免前后端状态字典不一致。</p>
     *
     * @return 状态机定义，含 statuses（状态列表）、transitions（流转表）
     */
    Map<String, Object> getStatusMachine();
}
