package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.annotation.AuditLog;
import avicit.form.datagovernance.common.DataGovernanceConstants;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dao.QualityCheckDao;
import avicit.form.datagovernance.dao.QualityIgnoreDao;
import avicit.form.datagovernance.dao.QualityRuleDao;
import avicit.form.datagovernance.dao.RelationConfigDao;
import avicit.form.datagovernance.dao.SchemaMonitorDao;
import avicit.form.datagovernance.entity.AbandonedTableInfo;
import avicit.form.datagovernance.entity.AllColumnsInfo;
import avicit.form.datagovernance.entity.QCIgnoreRule;
import avicit.form.datagovernance.entity.QualityIssue;
import avicit.form.datagovernance.entity.QualityRule;
import avicit.form.datagovernance.entity.RelationConfig;
import avicit.form.datagovernance.entity.TableInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 数据质量检查服务
 *
 * <p>功能描述：</p>
 * <ul>
 *   <li>缺少外键检查</li>
 *   <li>缺少索引检查</li>
 *   <li>命名规范检查</li>
 *   <li>类型不匹配检查</li>
 *   <li>孤立表检查</li>
 *   <li>支持按规则类型单独检查</li>
 *   <li>支持忽略规则配置</li>
 *   <li>支持 scope 三级过滤（ALL / TABLESPACE / TABLE）</li>
 *   <li>支持规则完整配置（columnPattern / tablespaceFilter / tableFilter / severity）</li>
 *   <li>支持任务追踪</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
@DS("lcqd")
public class QualityCheckService {

    private static final Logger log = LoggerFactory.getLogger(QualityCheckService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 范围类型：由监控条目驱动（P1-5）。
     *
     * <p>该类型下检查范围在执行期从 {@code QUALITY_MONITOR_ITEM} 解析，
     * 不依赖 {@code scopeConfig} 传参，实现"检查严格按监控配置执行"。</p>
     */
    public static final String SCOPE_TYPE_MONITOR_CONFIG = "MONITOR_CONFIG";

    /**
     * 【A1】是否启用「监控条目驱动检查项」。
     *
     * <p>开启后，检查引擎在执行每条规则前先判断目标对象是否在监控条目中声明了
     * 对应检查项（{@code QUALITY_MONITOR_ITEM.CHECK_ITEMS}）——<b>没配就不查</b>；
     * 关闭则退回原行为（按规则表对范围内对象全量执行）。用于行为异常时快速回退。</p>
     */
    @Value("${datagov.quality.monitor-item-driven:true}")
    private boolean monitorItemDriven;

    @Autowired
    private QualityCheckDao qualityCheckDao;

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private SchemaMonitorDao schemaMonitorDao;
    @Autowired
    private QualityIgnoreDao qualityIgnoreDao;
    @Autowired
    private QualityRuleDao qualityRuleDao;
    @Autowired
    private RelationConfigDao relationConfigDao;
    @Autowired
    private QualityCheckTaskService qualityCheckTaskService;

    @Autowired
    private AlertRuleEngineService alertRuleEngineService;

    @Autowired
    private GovernanceCalendarService governanceCalendarService;

    /**
     * 问题族服务 —— 检查完成后自动归族（生成问题族编号 ISSUE_GROUP_ID）。
     *
     * <p>2026-09-12 新增。原本 `refreshIssueFamilies()` 只被「重算问题族」按钮调用，
     * 导致每次检查后新建问题的族编号为空，必须人工重算一次。</p>
     *
     * <p>★ 必须 {@code @Lazy}：{@code QualityIssueServiceImpl} 已注入本类，
     * 直接注入会形成 QualityCheckService ↔ QualityIssueServiceImpl 循环依赖。</p>
     */
    @Autowired
    @Lazy
    private IQualityIssueService qualityIssueService;

    @Value("${datagov.monitor-owner:LCQD}")
    private String monitorOwner;
    @Value("${datagov.system-operator:SYSTEM}")
    private String systemOperator;

    /** 表名（大写） → 真实 owner 映射缓存，首次解析 owner 时加载 */
    private volatile Map<String, String> tableOwnerMap;

    private static final Pattern UPPER_UNDERSCORE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]*$");

    /**
     * 执行全部质量检查（事务内执行）。
     */
    @AuditLog(operationType = "QUERY", detail = "执行质量检查")
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> runQualityCheck(String scopeType, String scopeConfig, String ruleConfig, String operator) {
        return runQualityCheck(scopeType, scopeConfig, ruleConfig, operator, null);
    }

    /**
     * 执行全部质量检查（事务内执行，可指定外部已创建的任务ID）。
     *
     * <p>taskId 为 null 时内部自建任务（兼容定时任务/调度器调用）；</p>
     * <p>taskId 非空时复用外部任务记录（Controller 异步提交场景，避免双任务记录）。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> runQualityCheck(String scopeType, String scopeConfig, String ruleConfig, String operator, Long taskId) {
        log.info("开始执行质量检查, scope={}, operator={}, taskId={}", scopeType, operator, taskId);
        Map<String, Object> result = new HashMap<>();
        int totalIssues = 0;
        Map<String, Integer> issueCountByType = new HashMap<>();

        // 一次性预加载所有数据（消除重复查询）—— 使用实体类型
        List<AllColumnsInfo> allColumns = qualityCheckDao.getAllColumnsWithTableInfo(null);
        List<RelationConfig> allRelations = relationConfigDao.selectAll();
        // 【P1-8】只取启用中的忽略规则：停用的规则不参与抑制（便于临时关闭观察影响）
        List<QCIgnoreRule> ignoreRules = qualityIgnoreDao.findEnabledIgnoreRules();

        // 【安全加固】全量查询阈值告警：当列数或关系数超过阈值时记录警告，防止 OOM
        final int COLUMN_WARN_THRESHOLD = 20000;
        final int RELATION_WARN_THRESHOLD = 5000;
        if (allColumns.size() >= COLUMN_WARN_THRESHOLD) {
            log.warn("全量列数据已达 {} 条（阈值 {}），接近 ROWNUM 上限 50000，建议分批执行或缩窄 scope",
                    allColumns.size(), COLUMN_WARN_THRESHOLD);
        }
        if (allRelations.size() >= RELATION_WARN_THRESHOLD) {
            log.warn("全量关系数据已达 {} 条（阈值 {}），建议优化查询策略",
                    allRelations.size(), RELATION_WARN_THRESHOLD);
        }

        // Scope 过滤（fail-closed：范围配置解析失败时直接失败，绝不退化成全库扫描）
        List<AllColumnsInfo> filteredColumns;
        try {
            filteredColumns = applyTableFilter(allColumns, scopeType, scopeConfig);
        } catch (Exception e) {
            String msg = "监控范围配置解析失败，本次不执行检查：" + e.getMessage();
            log.error(msg, e);
            // 独立事务落库失败状态，避免随主事务回滚后任务永远停在 RUNNING
            if (taskId != null) {
                qualityCheckTaskService.finishTaskInNewTx(taskId, false, msg);
            }
            throw new DataGovernanceException(msg, e);
        }

        // 【A1】监控条目驱动"查什么"：加载条目检查项索引（MONITOR_CONFIG 且开关开启时非 null）
        MonitorCheckItemIndex checkItemIndex = loadCheckItemIndexIfNeeded(scopeType);

        // 【A2】加载字段绑定标准的格式/值域依据（FORMAT / VALUE_RANGE 使用；无绑定则为空索引）
        StandardFieldIndex standardIndex = loadStandardFieldIndex();

        // 获取所有规则
        List<QualityRule> rules = qualityRuleDao.findAllRules();

        // 解析 ruleConfig
        Set<String> ruleTypeFilter = parseRuleTypeFilter(ruleConfig);

        // 统计表数（去重）
        Set<String> distinctTables = collectDistinctTables(filteredColumns);

        // 计算启用的规则数
        int totalRules = countEnabledRules(rules, ruleTypeFilter);

        // 创建任务（外部已创建时复用 taskId，避免双任务记录）
        if (taskId == null) {
            taskId = qualityCheckTaskService.createTask(
                    "质量检查", "MANUAL", scopeType, scopeConfig, ruleConfig,
                    totalRules, distinctTables.size(), operator != null ? operator : systemOperator);
        } else {
            // 异步提交场景：创建时 totalRules/totalTables 未知（传 0），此处回填真实值
            qualityCheckTaskService.updateTotalMeta(taskId, totalRules, distinctTables.size());
        }

        // 收集所有质量问题
        List<QualityIssue> allIssues = new ArrayList<>();
        // 执行失败的规则（单条规则异常不再静默返回 0 问题，需在任务结果中显式暴露）
        List<String> failedRules = new ArrayList<>();
        int completedRules = 0;
        int checkedTables = 0;

        // 【P1-7】人工终止标记：逐规则检查，命中则停止后续规则并放弃落库
        boolean cancelled = false;
        try {
            for (QualityRule rule : rules) {
                if (qualityCheckTaskService.isCancelled(taskId)) {
                    cancelled = true;
                    log.warn("检查任务已被人工终止，停止执行: taskId={}, 已完成规则={}/{}",
                            taskId, completedRules, totalRules);
                    break;
                }
                String ruleType = rule.getRuleType();
                String enabled = rule.getEnabled();
                if (enabled == null || !"true".equalsIgnoreCase(enabled) && !"1".equals(enabled)) {
                    continue;
                }
                if (ruleTypeFilter != null && !ruleTypeFilter.contains(ruleType)) {
                    continue;
                }

                List<AllColumnsInfo> ruleColumns = applyRuleFilter(
                        filteredColumns, rule.getTablespaceFilter(), rule.getTableFilter());

                // 【A1】只查条目声明过的对象：无任何条目声明该检查项则跳过执行（没配就不查）
                if (checkItemIndex != null) {
                    ruleColumns = applyMonitorCheckItemFilter(ruleColumns, ruleType, checkItemIndex);
                    if (ruleColumns.isEmpty()) {
                        // 计入已完成规则：语义为"该规则已处理完毕，只是没有适用对象"
                        completedRules++;
                        log.info("规则 {} 无监控条目声明该检查项，跳过执行", ruleType);
                        qualityCheckTaskService.updateProgress(taskId, completedRules, checkedTables, totalIssues);
                        continue;
                    }
                }

                List<QualityIssue> issues;
                try {
                    issues = dispatchRuleCheck(rule, ruleColumns, allRelations, ignoreRules, standardIndex);
                } catch (Exception ruleEx) {
                    // 2026-11-06：单条规则执行失败不再静默返回空列表（看起来像“0 问题”），
                    // 记录失败原因并继续执行其余规则，最终写入任务失败原因与返回结果。
                    String failMsg = ruleType + "（" + rule.getRuleName() + "）：" + ruleEx.getMessage();
                    failedRules.add(failMsg);
                    log.error("规则执行失败，已跳过: {}", failMsg, ruleEx);
                    completedRules++;
                    qualityCheckTaskService.updateProgress(taskId, completedRules, checkedTables, totalIssues);
                    continue;
                }

                if (issues == null) {
                    continue;
                }

                allIssues.addAll(issues);
                issueCountByType.put(ruleType, issues.size());
                totalIssues += issues.size();
                completedRules++;
                checkedTables = distinctTables.size();

                qualityCheckTaskService.updateProgress(taskId, completedRules, checkedTables, totalIssues);
                log.info("{} 检查完成，发现 {} 个问题", ruleType, issues.size());
            }

            // 人工终止时放弃本次已收集的问题（避免"终止了却落了一半数据"的不一致状态）
            if (!cancelled && !allIssues.isEmpty()) {
                // 【A3】同批次内按「问题对象」去重：库侧幂等守卫只能看到已落库数据，
                // 同一对象被多条规则覆盖（如 NULL_RATE 的两条规则命中同一字段）时，
                // 同一条 INSERT..SELECT 内的重复行会全部通过守卫 → 需在内存侧先去重。
                List<QualityIssue> deduped = dedupIssues(allIssues);
                if (deduped.size() < allIssues.size()) {
                    log.info("同批次问题去重：{} -> {}", allIssues.size(), deduped.size());
                }
                allIssues = deduped;
                totalIssues = allIssues.size();
                // 先重开已闭环/已忽略的复现问题，再插入新问题（幂等守卫按问题对象判重，与状态无关）
                schemaMonitorDao.reopenRecurredIssues(allIssues);
                // 【方案A】刷新「已存在问题」的命中信息（LAST_TASK_ID / HIT_COUNT + 1）。
                // ★ 顺序不可颠倒：MERGE 必须在本批 INSERT 之前 ——
                //   否则本次新插入的行也会被匹配到，HIT_COUNT 与 LAST_TASK_ID 会被重复记账。
                if (taskId != null) {
                    schemaMonitorDao.markIssuesHitByTask(allIssues, taskId);
                }
                schemaMonitorDao.batchInsertQualityIssues(allIssues, taskId);
            }
            if (!failedRules.isEmpty()) {
                // 有规则执行失败：任务标记失败并写明原因，避免前端看到“0 问题”而误判质量良好
                qualityCheckTaskService.finishTask(taskId, false,
                        "部分规则执行失败（" + failedRules.size() + " 条）：" + joinPreview(failedRules, 3));
            } else {
                qualityCheckTaskService.finishTask(taskId, !cancelled,
                        cancelled ? "任务已被人工终止" : null);
            }

            // 自动同步治理日历事件
            try {
                StringBuilder desc = new StringBuilder();
                desc.append("检查范围: ").append(scopeType != null ? scopeType : "ALL");
                if (scopeConfig != null && !scopeConfig.isEmpty()) {
                    desc.append(" (").append(scopeConfig).append(")");
                }
                desc.append("，执行规则 ").append(completedRules).append(" 条，扫描表 ").append(checkedTables).append(" 张");
                desc.append("，发现质量问题 ").append(totalIssues).append(" 个");
                if (!failedRules.isEmpty()) {
                    desc.append("，执行失败规则 ").append(failedRules.size()).append(" 条");
                }
                if (!issueCountByType.isEmpty()) {
                    desc.append("（");
                    boolean first = true;
                    for (Map.Entry<String, Integer> e : issueCountByType.entrySet()) {
                        if (!first) desc.append("、");
                        desc.append(e.getKey()).append(":").append(e.getValue());
                        first = false;
                    }
                    desc.append("）");
                }
                governanceCalendarService.syncEvent(
                        GovernanceCalendarService.ET_QUALITY_CHECK,
                        "质量检查完成 - " + (scopeType != null ? scopeType : "全量"),
                        desc.toString(),
                        new Date(),
                        null,
                        operator != null ? operator : systemOperator,
                        GovernanceCalendarService.ST_COMPLETED,
                        null,
                        GovernanceCalendarService.SM_QUALITY,
                        taskId);
            } catch (Exception ex) {
                log.warn("质量检查完成后同步治理日历失败: {}", ex.getMessage());
            }

        } catch (Exception e) {
            log.error("质量检查异常: {}", e.getMessage(), e);
            // 独立事务：主事务回滚后任务仍能落到 FAILED，避免永远停在 RUNNING
            if (taskId != null) {
                qualityCheckTaskService.finishTaskInNewTx(taskId, false, e.getMessage());
            }
            throw e;
        } finally {
            // 【P1-7】清理终止标记，避免 taskId 复用（序列不会复用，但保持集合不膨胀）
            qualityCheckTaskService.clearCancellation(taskId);
        }

        result = buildQualityCheckResult(totalIssues, issueCountByType, taskId);
        if (!failedRules.isEmpty()) {
            // 把失败规则一并返回，前端/调用方可据此提示“本次结果不完整”
            result.put("failedRuleCount", failedRules.size());
            result.put("failedRules", failedRules);
        }
        log.info("质量检查完成，共发现 {} 个问题，失败规则 {} 条", totalIssues, failedRules.size());

        // 质量检查完成后，触发预警规则引擎评估（独立事务，失败不影响主流程）
        try {
            Map<String, Object> alertResult = alertRuleEngineService.evaluateRules();
            Object triggeredObj = alertResult.get("triggered");
            int triggered = triggeredObj instanceof Number ? ((Number) triggeredObj).intValue() : 0;
            Object failedObj = alertResult.get("failed");
            int alertRuleFailed = failedObj instanceof Number ? ((Number) failedObj).intValue() : 0;
            if (triggered > 0) {
                log.info("质量检查后触发 {} 条预警", triggered);
            }
            if (alertRuleFailed > 0) {
                // 预警评估失败也要体现在检查结果里，避免“0 预警”被误读为“无异常”
                result.put("alertRuleFailedCount", alertRuleFailed);
                log.warn("质量检查后预警评估失败 {} 条规则（本次预警结果不完整）", alertRuleFailed);
            }
        } catch (Exception ex) {
            log.warn("质量检查后触发预警规则评估失败: {}", ex.getMessage());
            result.put("alertRuleFailed", true);
        }

        // 检查完成后自动归族：生成问题族编号（ISSUE_GROUP_ID=QG0001…）/ 受影响数 / 整改模式。
        // 失败不影响检查结果 —— 仍可在「问题族」页手动点「重算问题族」补做。
        try {
            Map<String, Object> familyResult = qualityIssueService.refreshIssueFamilies();
            log.info("质量检查后自动归族完成: familyCount={}",
                    familyResult == null ? null : familyResult.get("familyCount"));
        } catch (Exception ex) {
            log.warn("质量检查后自动归族失败（可手动重算问题族）: {}", ex.getMessage());
        }
        return result;
    }

    /**
     * 执行指定类型的质量检查（事务内执行）。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> runCheckByType(String scopeType, String scopeConfig, String ruleConfig, String operator) {
        log.info("开始执行指定类型质量检查, scope={}, operator={}", scopeType, operator);
        Map<String, Object> result = new HashMap<>();

        List<AllColumnsInfo> allColumns = qualityCheckDao.getAllColumnsWithTableInfo(null);
        List<AllColumnsInfo> filteredColumns = applyTableFilter(allColumns, scopeType, scopeConfig);
        // 【A1】监控条目驱动"查什么"：加载条目检查项索引（MONITOR_CONFIG 且开关开启时非 null）
        MonitorCheckItemIndex checkItemIndex = loadCheckItemIndexIfNeeded(scopeType);
        // 【A2】加载字段绑定标准的格式/值域依据（FORMAT / VALUE_RANGE 使用）
        StandardFieldIndex standardIndex = loadStandardFieldIndex();
        List<RelationConfig> allRelations = relationConfigDao.selectAll();
        // 【P1-8】只取启用中的忽略规则：停用的规则不参与抑制（便于临时关闭观察影响）
        List<QCIgnoreRule> ignoreRules = qualityIgnoreDao.findEnabledIgnoreRules();

        List<String> ruleTypes = new ArrayList<>();
        if (ruleConfig != null && !ruleConfig.trim().isEmpty()) {
            try {
                @SuppressWarnings("unchecked")
                List<String> parsed = objectMapper.readValue(ruleConfig, List.class);
                ruleTypes = parsed;
            } catch (Exception e) {
                log.warn("解析 ruleConfig 失败: {}", e.getMessage());
            }
        }

        List<QualityRule> rules = qualityRuleDao.findAllRules();
        Map<String, QualityRule> ruleMap = new HashMap<>();
        for (QualityRule rule : rules) {
            ruleMap.put(rule.getRuleType(), rule);
        }

        List<QualityIssue> issues = new ArrayList<>();
        // 执行失败的规则（与主检查路径一致：失败必须显式暴露，不能当成 0 问题）
        List<String> failedRules = new ArrayList<>();
        String executedRuleType = null;

        for (String ruleType : ruleTypes) {
            QualityRule rule = ruleMap.get(ruleType);
            if (rule == null) continue;
            String enabled = rule.getEnabled();
            if (enabled == null || !"true".equalsIgnoreCase(enabled) && !"1".equals(enabled)) continue;

            List<AllColumnsInfo> ruleColumns = applyRuleFilter(
                    filteredColumns, rule.getTablespaceFilter(), rule.getTableFilter());

            // 【A1】只查条目声明过的对象：无任何条目声明该检查项则跳过执行（没配就不查）
            if (checkItemIndex != null) {
                ruleColumns = applyMonitorCheckItemFilter(ruleColumns, ruleType, checkItemIndex);
                if (ruleColumns.isEmpty()) {
                    log.info("规则 {} 无监控条目声明该检查项，跳过执行", ruleType);
                    continue;
                }
            }

            List<QualityIssue> ruleIssues;
            try {
                ruleIssues = dispatchRuleCheck(rule, ruleColumns, allRelations, ignoreRules, standardIndex);
            } catch (Exception ruleEx) {
                String failMsg = ruleType + "（" + rule.getRuleName() + "）：" + ruleEx.getMessage();
                failedRules.add(failMsg);
                log.error("规则执行失败，已跳过: {}", failMsg, ruleEx);
                continue;
            }

            if (ruleIssues == null) {
                continue;
            }

            issues.addAll(ruleIssues);
            executedRuleType = ruleType;
        }

        if (executedRuleType == null && issues.isEmpty()) {
            result.put("success", false);
            if (!failedRules.isEmpty()) {
                // 全部规则都失败时，必须返回失败原因，而不是“没有可执行的规则”
                result.put("message", "规则执行失败（" + failedRules.size() + " 条）：" + joinPreview(failedRules, 3));
                result.put("failedRuleCount", failedRules.size());
                result.put("failedRules", failedRules);
            } else {
                result.put("message", "没有可执行的规则或规则类型未知");
            }
            return result;
        }

        List<QualityIssue> dedupedIssues = issues;
        if (!issues.isEmpty()) {
            // 与异步检查路径保持一致：同批次去重 → 先重开复现问题 → 幂等插入
            dedupedIssues = dedupIssues(issues);
            schemaMonitorDao.reopenRecurredIssues(dedupedIssues);
            // 本路径为「指定类型检查」，无检查任务上下文 → taskId 传 null
            // （只插入新问题，不刷新命中信息；其 FIRST_TASK_ID 留待后续任务命中时补写）
            schemaMonitorDao.batchInsertQualityIssues(dedupedIssues, null);
        }

        result.put("success", true);
        result.put("ruleType", executedRuleType);
        result.put("issueCount", dedupedIssues.size());
        if (!failedRules.isEmpty()) {
            result.put("failedRuleCount", failedRules.size());
            result.put("failedRules", failedRules);
        }
        log.info("指定类型质量检查完成，{} 发现 {} 个问题，失败规则 {} 条",
                executedRuleType, dedupedIssues.size(), failedRules.size());

        // 与主检查路径一致：落库后自动归族，保证问题族编号/受影响数即时可见
        if (!dedupedIssues.isEmpty()) {
            try {
                qualityIssueService.refreshIssueFamilies();
            } catch (Exception ex) {
                log.warn("指定类型检查后自动归族失败（可手动重算问题族）: {}", ex.getMessage());
            }
        }
        return result;
    }

    /**
     * 同批次问题去重（A3）。
     *
     * <p>去重键与库侧幂等守卫一致：{@code 问题类型 + 库 + 表 + 列}。保留首次出现的记录
     * （即规则执行顺序更靠前的那条），避免同一对象被多条规则覆盖时写入多行。</p>
     *
     * @param issues 本批次收集的问题
     * @return 去重后的问题列表（保持原顺序）
     */
    private List<QualityIssue> dedupIssues(List<QualityIssue> issues) {
        Map<String, QualityIssue> unique = new LinkedHashMap<>();
        for (QualityIssue issue : issues) {
            String key = nvlStr(issue.getIssueType()) + "|" + nvlStr(issue.getTableOwner())
                    + "|" + nvlStr(issue.getTableName()) + "|" + nvlStr(issue.getColumnName());
            unique.putIfAbsent(key, issue);
        }
        return new ArrayList<>(unique.values());
    }

    /** null → ""（用于拼去重键，与库侧 NVL 语义保持一致） */
    private String nvlStr(String s) {
        return s == null ? "" : s;
    }

    // ======================== 修复验证 ========================

    /**
     * 验证指定问题是否仍然存在（重新执行对应检查规则，不写入数据库）。
     * @param issueType 问题类型（兼容 MISSING_FK / MISSING_FOREIGN_KEY 别名）
     * @param tableName 表名
     * @param columnName 列名（可为空，表级问题）
     * @return true 表示问题仍然存在；false 表示问题已解决或规则不存在/已禁用
     */
    public boolean isIssueStillPresent(String issueType, String tableName, String columnName) {
        if (issueType == null || issueType.trim().isEmpty() || tableName == null || tableName.trim().isEmpty()) {
            return false;
        }
        // 别名归一化：MISSING_FK 与 MISSING_FOREIGN_KEY 等价
        String normalizedType = "MISSING_FK".equals(issueType)
                ? DataGovernanceConstants.ISSUE_TYPE_MISSING_FOREIGN_KEY : issueType;

        List<QualityRule> rules = qualityRuleDao.findAllRules();
        QualityRule targetRule = null;
        for (QualityRule rule : rules) {
            if (normalizedType.equals(rule.getRuleType())) {
                targetRule = rule;
                break;
            }
        }
        if (targetRule == null) {
            log.warn("验证修复: 未找到类型为 [{}] 的规则，跳过重新检查", issueType);
            return false;
        }
        String enabled = targetRule.getEnabled();
        if (enabled == null || !"true".equalsIgnoreCase(enabled) && !"1".equals(enabled)) {
            log.warn("验证修复: 规则 [{}] 已禁用，跳过重新检查", issueType);
            return false;
        }

        List<AllColumnsInfo> allColumns = qualityCheckDao.getAllColumnsWithTableInfo(null);
        List<AllColumnsInfo> ruleColumns = applyRuleFilter(
                allColumns, targetRule.getTablespaceFilter(), targetRule.getTableFilter());
        List<RelationConfig> allRelations = relationConfigDao.selectAll();
        // 【P1-8】只取启用中的忽略规则：停用的规则不参与抑制（便于临时关闭观察影响）
        List<QCIgnoreRule> ignoreRules = qualityIgnoreDao.findEnabledIgnoreRules();

        List<QualityIssue> issues = dispatchRuleCheck(targetRule, ruleColumns, allRelations, ignoreRules,
                loadStandardFieldIndex());
        if (issues == null || issues.isEmpty()) {
            return false;
        }

        // 检查重新执行后是否仍存在与原问题相同（表名+列名匹配）的问题
        for (QualityIssue found : issues) {
            if (!tableName.equals(found.getTableName())) {
                continue;
            }
            // 表级问题（columnName 为空）只要表名匹配即视为仍存在
            if (columnName == null || columnName.trim().isEmpty()) {
                return true;
            }
            if (columnName.equals(found.getColumnName())) {
                return true;
            }
        }
        return false;
    }

    // ======================== 规则分发与解析 ========================

    /**
     * 根据规则类型分发到对应的检查方法。
     * @param rule 质量规则
     * @param ruleColumns 过滤后的列信息
     * @param allRelations 全量关系配置
     * @param ignoreRules 忽略规则
     * @param stdIndex 字段绑定标准的格式/值域约束索引（A2，可为 null）
     * @return 检查结果列表；null 表示未知规则类型（调用方应跳过）
     */
    private List<QualityIssue> dispatchRuleCheck(QualityRule rule, List<AllColumnsInfo> ruleColumns,
            List<RelationConfig> allRelations, List<QCIgnoreRule> ignoreRules,
            StandardFieldIndex stdIndex) {
        String ruleType = rule.getRuleType();
        String columnPattern = rule.getColumnPattern();
        String severity = rule.getSeverity();

        // ★ 列级检查的作用列：按 COLUMN_PATTERN 限定（2026-11-09 修复）
        //   原实现把「整表所有列」直接交给 checkFormat/checkValueRange/checkNullRate/checkDuplicateRate，
        //   规则里配置的 COLUMN_PATTERN 被忽略 —— 表现为「给 STRU_CODE 配的正则，把整表列全查了」，
        //   产出大量误报。表级检查（ORPHAN_TABLE/行数/主键等）仍用全表列。
        List<AllColumnsInfo> columnScoped = filterByColumnPattern(ruleColumns, columnPattern);

        if (DataGovernanceConstants.ISSUE_TYPE_MISSING_FOREIGN_KEY.equals(ruleType)) {
            return checkMissingForeignKey(ruleColumns, allRelations, ignoreRules, columnPattern, severity);
        } else if ("MISSING_INDEX".equals(ruleType)) {
            return checkMissingIndex(ruleColumns, allRelations, ignoreRules, columnPattern, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_MISSING_PRIMARY_KEY.equals(ruleType)) {
            return checkMissingPrimaryKey(ruleColumns, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_MISSING_COMMENT.equals(ruleType)) {
            return checkMissingComment(ruleColumns, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_NAMING_CONVENTION.equals(ruleType)) {
            return checkNamingConvention(ruleColumns, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_TYPE_MISMATCH.equals(ruleType)) {
            return checkTypeMismatch(ruleColumns, allRelations, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_ORPHAN_TABLE.equals(ruleType)) {
            return checkOrphanTable(allRelations, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_CUSTOM_SQL.equals(ruleType)) {
            return checkCustomSql(rule, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_NULL_RATE.equals(ruleType)) {
            return checkNullRate(rule, columnScoped, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_DUPLICATE_RATE.equals(ruleType)) {
            return checkDuplicateRate(rule, columnScoped, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_VALUE_RANGE.equals(ruleType)) {
            return checkValueRange(rule, columnScoped, ignoreRules, severity, stdIndex);
        } else if (DataGovernanceConstants.ISSUE_TYPE_ROW_COUNT.equals(ruleType)) {
            return checkRowCount(rule, ruleColumns, ignoreRules, severity);
        } else if (DataGovernanceConstants.ISSUE_TYPE_FORMAT.equals(ruleType)) {
            return checkFormat(rule, columnScoped, ignoreRules, severity, stdIndex);
        } else if (DataGovernanceConstants.ISSUE_TYPE_VOLUME_ANOMALY.equals(ruleType)) {
            return checkVolumeAnomaly(rule, ruleColumns, ignoreRules, severity);
        }
        // 未知类型返回空列表而非 null：调用方直接 addAll，返回 null 会抛 NPE
        // 并被记成"规则执行失败"，把配置问题伪装成运行故障（2026-11-09 修复）。
        log.warn("跳过未知规则类型: {}（规则：{}）。执行器仅支持 FORMAT/VALUE_RANGE/NULL_RATE 等已注册类型",
                ruleType, rule.getRuleName());
        return new ArrayList<>();
    }

    /**
     * 按规则配置的 COLUMN_PATTERN 限定参与检查的列（列级检查专用）。
     *
     * <p>口径与 checkMissingForeignKey / checkMissingIndex 一致：当作**正则**匹配列名；
     * 未配置则返回原列表（表示作用于全表列）；正则非法时降级为全表并告警，不阻断检查。</p>
     *
     * @param columns       候选列
     * @param columnPattern 规则配置的列名正则
     * @return 命中的列
     */
    private List<AllColumnsInfo> filterByColumnPattern(List<AllColumnsInfo> columns, String columnPattern) {
        if (columns == null || columns.isEmpty()) {
            return columns;
        }
        if (columnPattern == null || columnPattern.trim().isEmpty()) {
            return columns;
        }
        Pattern p;
        try {
            p = Pattern.compile(columnPattern.trim(), Pattern.CASE_INSENSITIVE);
        } catch (Exception e) {
            log.warn("COLUMN_PATTERN 非法正则，按全表列执行: {}", columnPattern);
            return columns;
        }
        List<AllColumnsInfo> matched = new ArrayList<>();
        for (AllColumnsInfo col : columns) {
            if (col != null && col.getColumnName() != null && p.matcher(col.getColumnName()).find()) {
                matched.add(col);
            }
        }
        return matched;
    }

    /**
     * 解析 ruleConfig JSON 字符串为规则类型过滤集合。
     * @param ruleConfig JSON 格式的规则类型列表
     * @return 规则类型集合；null 表示不过滤
     */
    private Set<String> parseRuleTypeFilter(String ruleConfig) {
        if (ruleConfig == null || ruleConfig.trim().isEmpty()) {
            return null;
        }
        String trimmed = ruleConfig.trim();
        // 兼容 JSON 数组格式 ["A","B"]
        if (trimmed.startsWith("[")) {
            try {
                @SuppressWarnings("unchecked")
                List<String> configList = objectMapper.readValue(trimmed, List.class);
                return new HashSet<>(configList);
            } catch (Exception e) {
                log.warn("解析 ruleConfig JSON 数组失败，按逗号分隔处理: {}", e.getMessage());
            }
        }
        // 兼容 DTO 约定的逗号分隔格式 "A,B" 与单值 "A"
        Set<String> types = new HashSet<>();
        for (String s : trimmed.split(",")) {
            String v = s.trim();
            if (!v.isEmpty()) {
                types.add(v);
            }
        }
        return types.isEmpty() ? null : types;
    }

    /**
     * 统计启用的规则数量（满足过滤条件的）。
     * @param rules 全量规则
     * @param ruleTypeFilter 规则类型过滤；null 表示不过滤
     * @return 启用且匹配过滤条件的规则数
     */
    private int countEnabledRules(List<QualityRule> rules, Set<String> ruleTypeFilter) {
        int count = 0;
        for (QualityRule rule : rules) {
            if (rule.getEnabled() == null
                    || !"true".equalsIgnoreCase(rule.getEnabled()) && !"1".equals(rule.getEnabled())) {
                continue;
            }
            String rt = rule.getRuleType();
            if (ruleTypeFilter == null || ruleTypeFilter.contains(rt)) {
                count++;
            }
        }
        return count;
    }

    /** 收集过滤后列中涉及的去重表名集合。 */
    private Set<String> collectDistinctTables(List<AllColumnsInfo> filteredColumns) {
        Set<String> distinctTables = new HashSet<>();
        for (AllColumnsInfo col : filteredColumns) {
            distinctTables.add(col.getTableName());
        }
        return distinctTables;
    }

    /**
     * 拼接失败规则预览（最多 max 条，超出部分用“等 N 条”概括）
     * @param list 失败规则描述
     * @param max 最多展示条数
     * @return 预览文本
     */
    private String joinPreview(List<String> list, int max) {
        if (list == null || list.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int size = Math.min(max, list.size());
        for (int i = 0; i < size; i++) {
            if (i > 0) sb.append("；");
            sb.append(list.get(i));
        }
        if (list.size() > size) sb.append(" 等 ").append(list.size()).append(" 条");
        return sb.toString();
    }

    /** 构建质量检查结果 Map。 */
    private Map<String, Object> buildQualityCheckResult(int totalIssues,
            Map<String, Integer> issueCountByType, Long taskId) {
        Map<String, Object> result = new HashMap<>();
        result.put("totalIssues", totalIssues);
        result.put("issueCountByType", issueCountByType);
        result.put("checkTime", new Date());
        result.put("taskId", taskId);
        return result;
    }

    // ======================== Scope过滤 ========================

    private List<AllColumnsInfo> applyTableFilter(List<AllColumnsInfo> allColumns, String scopeType, String scopeConfig) {
        // 【P1-5】监控条目驱动：范围在执行期从 QUALITY_MONITOR_ITEM 解析，
        // 不依赖 scopeConfig（574 张表的 JSON 会超出 SCOPE_CONFIG 的 VARCHAR2(2000)）
        if (SCOPE_TYPE_MONITOR_CONFIG.equals(scopeType)) {
            return filterByMonitorConfig(allColumns);
        }
        if ("ALL".equals(scopeType) || scopeConfig == null || scopeConfig.isEmpty()) {
            return allColumns;
        }
        List<AllColumnsInfo> filtered = new ArrayList<>();
        try {
            if ("TABLESPACE".equals(scopeType)) {
                @SuppressWarnings("unchecked")
                List<String> tsList = objectMapper.readValue(scopeConfig, List.class);
                Set<String> tsSet = new HashSet<>(tsList);
                for (AllColumnsInfo col : allColumns) {
                    if (tsSet.contains(col.getTablespace())) {
                        filtered.add(col);
                    }
                }
            } else if ("TABLE".equals(scopeType)) {
                // 兼容两种约定：DTO 注释格式 {"tables":[{ts,tn}]} 与直接 List 格式 [{ts,tn}]
                List<Map<String, Object>> tableList = null;
                try {
                    Map<String, Object> wrapped = objectMapper.readValue(scopeConfig, Map.class);
                    if (wrapped != null && wrapped.get("tables") instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> inner = (List<Map<String, Object>>) wrapped.get("tables");
                        tableList = inner;
                    }
                } catch (Exception ignore) {
                    // 非对象格式（直接 List），走下方解析
                }
                if (tableList == null) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> direct = objectMapper.readValue(scopeConfig, List.class);
                    tableList = direct;
                }
                Set<String> tableKeys = new HashSet<>();
                for (Map<String, Object> t : tableList) {
                    tableKeys.add(t.get("ts") + "." + t.get("tn"));
                }
                for (AllColumnsInfo col : allColumns) {
                    String key = col.getTablespace() + "." + col.getTableName();
                    if (tableKeys.contains(key)) {
                        filtered.add(col);
                    }
                }
            } else {
                return allColumns;
            }
        } catch (Exception e) {
            // 2026-11-06：原实现「解析失败回退全量」，既越过既定治理边界又可能拖垮数据库，
            // 且用户只会看到问题数暴增、无法察觉是配置坏了。改为显式失败（由调用方标记任务失败）。
            throw new DataGovernanceException(
                    "监控范围配置解析失败（scopeType=" + scopeType + "）：" + e.getMessage(), e);
        }
        return filtered;
    }

    /**
     * 按监控条目过滤（P1-5）。
     *
     * <p>取 {@code QUALITY_MONITOR_ITEM} 中所有启用条目的「表空间.表名」集合，
     * 与列信息做匹配。语义：<b>配置了才查</b>——这是消除"全库盲扫 + 推断噪声"的根本手段。</p>
     *
     * <p><b>失败时返回空集合（fail-closed）而非全量</b>：若条目查询异常，
     * 宁可本次不检查，也不能退化成全库扫描——后者会在无配置依据的情况下
     * 产生大量推断类问题，与本次改造目标相悖。</p>
     *
     * @param allColumns 全量列信息
     * @return 命中监控条目的列信息
     */
    private List<AllColumnsInfo> filterByMonitorConfig(List<AllColumnsInfo> allColumns) {
        try {
            List<String> keys = qualityCheckDao.findEnabledMonitorTables();
            if (keys == null || keys.isEmpty()) {
                log.warn("监控条目为空，MONITOR_CONFIG 范围无对象可查（请先在「监控配置 → 监控条目」中生成条目）");
                return new ArrayList<>();
            }
            Set<String> scopeKeys = new HashSet<>(keys);
            List<AllColumnsInfo> filtered = new ArrayList<>();
            for (AllColumnsInfo col : allColumns) {
                String key = col.getTablespace() + "." + col.getTableName();
                if (scopeKeys.contains(key)) {
                    filtered.add(col);
                }
            }
            log.info("监控条目驱动范围：条目覆盖 {} 张表，实际匹配 {} 列", scopeKeys.size(), filtered.size());
            return filtered;
        } catch (Exception e) {
            log.error("解析监控条目范围失败，本次按空范围执行（不退回全量）", e);
            return new ArrayList<>();
        }
    }

    // ======================== 【A1】监控条目驱动"查什么" ========================

    /**
     * 监控条目的检查项索引（A1）。
     *
     * <p>由 {@code QUALITY_MONITOR_ITEM} 构建两个索引：</p>
     * <ul>
     *   <li>{@code tableItems}：{@code 表空间.表名 → 检查项集合}（表级条目，作用于整张表含所有列）</li>
     *   <li>{@code columnItems}：{@code 表空间.表名.列名 → 检查项集合}（字段级条目）</li>
     * </ul>
     */
    private static class MonitorCheckItemIndex {
        private final Map<String, Set<String>> tableItems = new HashMap<>();
        private final Map<String, Set<String>> columnItems = new HashMap<>();

        boolean isEmpty() {
            return tableItems.isEmpty() && columnItems.isEmpty();
        }
    }

    /**
     * 加载监控条目的检查项索引（A1）。
     *
     * <p>异常时抛给调用方处理，由调用方按 fail-closed 决定（不执行任何规则），
     * 避免在无配置依据时退化成全量检查。</p>
     *
     * @return 检查项索引
     */
    /**
     * 按范围类型决定是否加载监控条目检查项索引（A1）。
     *
     * @param scopeType 范围类型
     * @return MONITOR_CONFIG 且开关开启时返回索引；否则返回 {@code null}（不做检查项过滤，保持原行为）
     */
    private MonitorCheckItemIndex loadCheckItemIndexIfNeeded(String scopeType) {
        if (!monitorItemDriven || !SCOPE_TYPE_MONITOR_CONFIG.equals(scopeType)) {
            return null;
        }
        return loadMonitorCheckItemIndex();
    }

    private MonitorCheckItemIndex loadMonitorCheckItemIndex() {
        MonitorCheckItemIndex index = new MonitorCheckItemIndex();
        List<Map<String, Object>> rows = qualityCheckDao.findMonitorItemCheckItems();
        if (rows == null) {
            return index;
        }
        for (Map<String, Object> row : rows) {
            String ts = strVal(row.get("tablespace"));
            String tn = strVal(row.get("tableName"));
            String cn = strVal(row.get("columnName"));
            String items = strVal(row.get("checkItems"));
            if (ts == null || tn == null || items == null) {
                continue;
            }
            Set<String> itemSet = new HashSet<>();
            for (String it : items.split(",")) {
                String v = it.trim().toUpperCase();
                if (!v.isEmpty()) {
                    itemSet.add(v);
                }
            }
            if (itemSet.isEmpty()) {
                continue;
            }
            if (cn == null) {
                // 表级条目：检查项作用于整张表（含所有列）
                index.tableItems.computeIfAbsent(ts + "." + tn, k -> new HashSet<>()).addAll(itemSet);
            } else {
                index.columnItems.computeIfAbsent(ts + "." + tn + "." + cn, k -> new HashSet<>()).addAll(itemSet);
            }
        }
        log.info("监控条目检查项索引：表级 {} 张、字段级 {} 个",
                index.tableItems.size(), index.columnItems.size());
        return index;
    }

    /**
     * 按监控条目的检查项声明过滤（A1）。
     *
     * <p>一个列对象参与某规则检查的条件：<b>其所属表的表级条目声明了该检查项</b>，
     * 或其自身字段级条目声明了该检查项。两者皆无则不查——这是"依据驱动"的落点，
     * 也是消除命名推断类噪声的根本手段。</p>
     *
     * @param columns  经范围与规则过滤后的列
     * @param ruleType 当前执行的规则类型（与检查项标识同名）
     * @param index    监控条目检查项索引
     * @return 命中条目声明的列
     */
    private List<AllColumnsInfo> applyMonitorCheckItemFilter(List<AllColumnsInfo> columns,
                                                            String ruleType, MonitorCheckItemIndex index) {
        if (index == null || index.isEmpty()) {
            return new ArrayList<>();
        }
        String rt = ruleType == null ? "" : ruleType.trim().toUpperCase();
        List<AllColumnsInfo> result = new ArrayList<>();
        for (AllColumnsInfo col : columns) {
            String tableKey = col.getTablespace() + "." + col.getTableName();
            Set<String> tableItems = index.tableItems.get(tableKey);
            if (tableItems != null && tableItems.contains(rt)) {
                result.add(col);
                continue;
            }
            Set<String> columnItems = index.columnItems.get(tableKey + "." + col.getColumnName());
            if (columnItems != null && columnItems.contains(rt)) {
                result.add(col);
            }
        }
        return result;
    }

    /** 取 Map 中的字符串值（null 与空白均返回 null） */
    private String strVal(Object o) {
        if (o == null) {
            return null;
        }
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }

    /** 取 Map 中的数值（Oracle NUMBER 可能返回 BigDecimal；null/非数值返回 null） */
    private Double numVal(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number) {
            return ((Number) o).doubleValue();
        }
        try {
            String s = String.valueOf(o).trim();
            return s.isEmpty() ? null : Double.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ======================== 【A2】数据标准驱动"格式/值域"依据 ========================

    /**
     * 单个字段的标准约束（A2）。
     *
     * <p>来源为监控条目绑定的 {@code DATA_STANDARD_ITEM}：格式取 {@code REGEX_PATTERN}，
     * 值域取 {@code MIN_VALUE / MAX_VALUE / ENUM_VALUES}。</p>
     */
    private static class StandardFieldRule {
        private String standardName;
        private String valueType;
        private String regexPattern;
        private Double minValue;
        private Double maxValue;
        private String enumValues;

        String getStandardName() {
            return standardName;
        }

        String getRegexPattern() {
            return regexPattern;
        }

        Double getMinValue() {
            return minValue;
        }

        Double getMaxValue() {
            return maxValue;
        }

        String getEnumValues() {
            return enumValues;
        }
    }

    /**
     * 标准约束索引（A2）：{@code 表空间.表名.列名 → 标准约束}。
     *
     * <p>键统一转大写，避免 Oracle 元数据大小写差异导致匹配失败。</p>
     */
    private static class StandardFieldIndex {
        private final Map<String, StandardFieldRule> byColumn = new HashMap<>();

        void put(String tablespace, String tableName, String columnName, StandardFieldRule rule) {
            byColumn.put(key(tablespace, tableName, columnName), rule);
        }

        StandardFieldRule get(String tablespace, String tableName, String columnName) {
            if (tableName == null || columnName == null) {
                return null;
            }
            return byColumn.get(key(tablespace, tableName, columnName));
        }

        int size() {
            return byColumn.size();
        }

        private static String key(String tablespace, String tableName, String columnName) {
            return (tablespace == null ? "" : tablespace.toUpperCase()) + "."
                    + tableName.toUpperCase() + "." + columnName.toUpperCase();
        }
    }

    /**
     * 加载监控条目绑定标准条目的格式/值域约束（A2）。
     *
     * <p><b>失败时返回空索引而非抛异常</b>：内容类检查（FORMAT/VALUE_RANGE）在无标准依据时
     * 会自然跳过对应字段（fail-safe），不会退化成本库盲扫产生噪声。</p>
     *
     * @return 标准约束索引（可能为空）
     */
    private StandardFieldIndex loadStandardFieldIndex() {
        StandardFieldIndex index = new StandardFieldIndex();
        try {
            List<Map<String, Object>> rows = qualityCheckDao.findStandardBoundFields();
            if (rows == null || rows.isEmpty()) {
                log.info("标准约束索引：监控条目尚未绑定数据标准条目，FORMAT/VALUE_RANGE 将仅按规则配置执行");
                return index;
            }
            for (Map<String, Object> row : rows) {
                String ts = strVal(row.get("tablespace"));
                String tn = strVal(row.get("tableName"));
                String cn = strVal(row.get("columnName"));
                if (ts == null || tn == null || cn == null) {
                    continue;
                }
                StandardFieldRule r = new StandardFieldRule();
                r.standardName = strVal(row.get("standardName"));
                r.valueType = strVal(row.get("valueType"));
                r.regexPattern = strVal(row.get("regexPattern"));
                r.minValue = numVal(row.get("minValue"));
                r.maxValue = numVal(row.get("maxValue"));
                r.enumValues = strVal(row.get("enumValues"));
                index.put(ts.toUpperCase(), tn.toUpperCase(), cn.toUpperCase(), r);
            }
            log.info("标准约束索引：{} 个字段绑定标准条目", index.size());
        } catch (Exception e) {
            log.warn("加载标准约束索引失败，FORMAT/VALUE_RANGE 将仅按规则配置执行: {}", e.getMessage());
        }
        return index;
    }

    /**
     * 取列所属的 schema（库名），用于拼「schema.表名」的动态 SQL。
     *
     * <p><b>必须用 owner 而不是 tablespace</b>：{@code AllColumnsInfo.tablespace} 是 Oracle
     * 存储表空间名（如 CPS5_ALL / DW_DWD），只有所有者才是 schema（如 CPS5ALL / LCQD）。
     * 二者在多数表上同名，但存储于非默认表空间的表不同名——用错会静默产生 ORA-00942
     * （检查被逐列降级跳过，表现为"该表什么都没查出来"）。</p>
     *
     * @param col 列信息
     * @return 大写 schema 名；owner 缺失时回退 tablespace（兼容旧数据），仍为空返回空串
     */
    private String schemaOf(AllColumnsInfo col) {
        if (col == null) {
            return "";
        }
        String owner = col.getOwner();
        if (owner != null && !owner.trim().isEmpty()) {
            return owner.trim().toUpperCase();
        }
        return col.getTablespace() == null ? "" : col.getTablespace().toUpperCase();
    }

    /** 判断是否字符型列（FORMAT 检查适用对象） */
    private boolean isCharType(String dataType) {
        if (dataType == null) {
            return false;
        }
        String d = dataType.toUpperCase();
        return d.startsWith("VARCHAR") || d.startsWith("NVARCHAR")
                || d.startsWith("CHAR") || d.startsWith("NCHAR");
    }

    /** 解析阈值配置中的 pattern（正则）。未配置返回 null */
    private String parsePattern(String configJson) {
        if (configJson == null || configJson.trim().isEmpty()) {
            return null;
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> config = objectMapper.readValue(configJson, Map.class);
            Object p = config.get("pattern");
            if (p == null) {
                return null;
            }
            String s = String.valueOf(p).trim();
            return s.isEmpty() ? null : s;
        } catch (Exception e) {
            log.warn("解析阈值配置 pattern 失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 格式规则（A2）：按正则校验字段取值格式，统计不符合格式的行数与占比。
     *
     * <p>校验依据优先级：<b>规则 {@code THRESHOLD_CONFIG.pattern} &gt; 字段绑定标准的 {@code REGEX_PATTERN}</b>；
     * 两者皆无则跳过该字段（没有依据就不检查）。</p>
     *
     * <p>THRESHOLD_CONFIG 格式：{@code {"pattern": "^P[0-9]{3}$", "threshold": 1.0}}，
     * threshold 为「不合格率上限（%）」，默认 0 —— 只要存在不符合格式的数据即报告。</p>
     *
     * <p>空值不视为格式错误（空值由 NULL_RATE 检查负责），故统计时排除 NULL。</p>
     *
     * @param rule        质量规则
     * @param ruleColumns 经范围、条目声明过滤后的列
     * @param ignoreRules 忽略规则
     * @param severity    严重级别
     * @param stdIndex    标准约束索引（可为 null）
     * @return 发现的问题列表
     */
    private List<QualityIssue> checkFormat(QualityRule rule, List<AllColumnsInfo> ruleColumns,
            List<QCIgnoreRule> ignoreRules, String severity, StandardFieldIndex stdIndex) {
        List<QualityIssue> issues = new ArrayList<>();
        String rulePattern = parsePattern(rule.getThresholdConfig());
        double threshold = parseThreshold(rule.getThresholdConfig(), 0.0);
        int skippedNoPattern = 0;

        for (AllColumnsInfo col : ruleColumns) {
            if (col == null || col.getColumnName() == null || col.getTableName() == null) {
                continue;
            }
            if (!isCharType(col.getDataType())) {
                continue;
            }
            if (isIgnored(ignoreRules, col.getTableName(), col.getColumnName(),
                    DataGovernanceConstants.ISSUE_TYPE_FORMAT)) {
                continue;
            }
            StandardFieldRule std = stdIndex == null ? null
                    : stdIndex.get(col.getTablespace(), col.getTableName(), col.getColumnName());
            String pattern = rulePattern != null ? rulePattern
                    : (std == null ? null : std.getRegexPattern());
            if (pattern == null) {
                skippedNoPattern++;
                continue;
            }

            String owner = schemaOf(col);
            String table = col.getTableName().toUpperCase();
            String column = col.getColumnName().toUpperCase();
            try {
                // Oracle 侧用 REGEXP_LIKE 统计，避免把整列数据拉到内存
                String query = "SELECT COUNT(*) AS TOTAL, "
                        + "SUM(CASE WHEN \"" + column + "\" IS NOT NULL AND NOT REGEXP_LIKE(\""
                        + column + "\", ?) THEN 1 ELSE 0 END) AS BAD FROM "
                        + owner + ".\"" + table + "\"";
                List<Map<String, Object>> res = jdbcTemplate.queryForList(query, pattern);
                if (res.isEmpty()) {
                    continue;
                }
                Double totalObj = numVal(res.get(0).get("TOTAL"));
                Double badObj = numVal(res.get(0).get("BAD"));
                long total = totalObj == null ? 0L : totalObj.longValue();
                long bad = badObj == null ? 0L : badObj.longValue();
                if (total <= 0 || bad <= 0) {
                    continue;
                }
                double badRate = Math.round(bad * 10000.0 / total) / 100.0;
                if (badRate > threshold) {
                    QualityIssue issue = new QualityIssue();
                    issue.setTableOwner(resolveOwner(col.getTableName()));
                    issue.setTableName(col.getTableName());
                    issue.setTablespaceName(col.getTablespace());
                    issue.setIssueType(DataGovernanceConstants.ISSUE_TYPE_FORMAT);
                    issue.setColumnName(col.getColumnName());
                    issue.setRuleName(rule.getRuleName());
                    issue.setRuleType(DataGovernanceConstants.ISSUE_TYPE_FORMAT);
                    issue.setSeverity(severity);
                    issue.setDescription("字段 " + col.getTableName() + "." + col.getColumnName()
                            + " 有 " + bad + " 行不符合格式 " + pattern
                            + "（不合格率 " + badRate + "% 超过阈值 " + threshold + "%）");
                    String stdName = (std == null || std.getStandardName() == null) ? null
                            : "「" + std.getStandardName() + "」";
                    issue.setSuggestion("建议按数据标准" + (stdName == null ? "" : stdName)
                            + "的格式约束清洗该字段数据，并在数据入库环节增加格式校验");
                    issues.add(issue);
                }
            } catch (Exception e) {
                // 无效正则（ORA-12729）等按列降级，不影响其它字段
                log.warn("FORMAT 检查 [{}].[{}] 失败: {}", col.getTableName(), col.getColumnName(), e.getMessage());
            }
        }
        if (skippedNoPattern > 0) {
            log.info("FORMAT 规则 [{}]：{} 个字段无正则依据（规则未配 pattern 且标准未定义），已跳过",
                    rule.getRuleName(), skippedNoPattern);
        }
        log.info("FORMAT 规则 [{}] 执行完成，发现 {} 个问题", rule.getRuleName(), issues.size());
        return issues;
    }

    private List<AllColumnsInfo> applyRuleFilter(List<AllColumnsInfo> columns, String tablespaceFilter, String tableFilter) {
        List<String> tsFilters = parseFilter(tablespaceFilter);
        List<String> tblFilters = parseFilter(tableFilter);
        if ((tsFilters == null || tsFilters.isEmpty()) && (tblFilters == null || tblFilters.isEmpty())) {
            return columns;
        }
        List<AllColumnsInfo> filtered = new ArrayList<>();
        for (AllColumnsInfo col : columns) {
            String ts = col.getTablespace();
            String tn = col.getTableName();
            boolean match = true;
            if (tsFilters != null && !tsFilters.isEmpty()) {
                match = tsFilters.contains(ts);
            }
            if (match && tblFilters != null && !tblFilters.isEmpty()) {
                match = tblFilters.contains(tn);
            }
            if (match) filtered.add(col);
        }
        return filtered;
    }

    // ======================== 检查方法 ========================

    private List<QualityIssue> checkMissingForeignKey(
            List<AllColumnsInfo> allColumns, List<RelationConfig> allRelations,
            List<QCIgnoreRule> ignoreRules, String columnPattern, String severity) {
        log.debug("执行缺少外键检查");
        Pattern pattern = Pattern.compile(columnPattern != null && !columnPattern.isEmpty() ? columnPattern : "_ID$");
        Set<String> approvedChildColumns = getApprovedChildColumns(allRelations);
        List<QualityIssue> issues = new ArrayList<>();

        for (AllColumnsInfo col : allColumns) {
            String columnName = col.getColumnName();
            String tableName = col.getTableName();
            String tablespace = col.getTablespace();
            if (columnName == null || !pattern.matcher(columnName.toUpperCase()).find()) continue;
            String key = tableName + "." + columnName;
            if (approvedChildColumns.contains(key)) continue;
            if (isIgnored(ignoreRules, tableName, columnName, DataGovernanceConstants.ISSUE_TYPE_MISSING_FOREIGN_KEY)) continue;

            QualityIssue issue = new QualityIssue();
            issue.setTableOwner( resolveOwner(tableName));
            issue.setTableName( tableName);
            issue.setTablespaceName( tablespace);
            issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_MISSING_FOREIGN_KEY);
            issue.setColumnName( columnName);
            issue.setRuleName( "缺少外键");
            issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_MISSING_FOREIGN_KEY);
            issue.setSeverity( severity);
            issue.setDescription( "字段 " + columnName + " 疑似外键但未配置关系");
            issue.setSuggestion( "建议为 " + tableName + "." + columnName + " 配置外键关系");
            issues.add(issue);
        }
        return issues;
    }

    private List<QualityIssue> checkMissingIndex(
            List<AllColumnsInfo> allColumns, List<RelationConfig> allRelations,
            List<QCIgnoreRule> ignoreRules, String columnPattern, String severity) {
        log.debug("执行缺少索引检查");
        Set<String> indexedColumns = new HashSet<>(qualityCheckDao.getIndexedColumns(null));
        Set<String> fkColumns = new HashSet<>(qualityCheckDao.getFKConstraintColumns(null));
        indexedColumns.addAll(fkColumns);
        Pattern pattern = Pattern.compile(columnPattern != null && !columnPattern.isEmpty() ? columnPattern : "_ID$|_CODE$|_NO$");

        List<QualityIssue> issues = new ArrayList<>();
        for (AllColumnsInfo col : allColumns) {
            String columnName = col.getColumnName();
            String tableName = col.getTableName();
            String tablespace = col.getTablespace();
            if (columnName == null || !pattern.matcher(columnName.toUpperCase()).find()) continue;
            String key = tableName + "." + columnName;
            if (indexedColumns.contains(key)) continue;
            if (isIgnored(ignoreRules, tableName, columnName, "MISSING_INDEX")) continue;

            QualityIssue issue = new QualityIssue();
            issue.setTableOwner( resolveOwner(tableName));
            issue.setTableName( tableName);
            issue.setTablespaceName( tablespace);
            issue.setIssueType( "MISSING_INDEX");
            issue.setColumnName( columnName);
            issue.setRuleName( "缺少索引");
            issue.setRuleType( "MISSING_INDEX");
            issue.setSeverity( severity);
            issue.setDescription( "字段 " + columnName + " 疑似需要索引但未建立");
            issue.setSuggestion( "建议为 " + tableName + "." + columnName + " 创建索引");
            issues.add(issue);
        }
        return issues;
    }

    private List<QualityIssue> checkNamingConvention(
            List<AllColumnsInfo> allColumns, List<QCIgnoreRule> ignoreRules, String severity) {
        log.debug("执行命名规范检查");
        Set<String> checkedTables = new HashSet<>();
        List<QualityIssue> issues = new ArrayList<>();

        for (AllColumnsInfo col : allColumns) {
            String tableName = col.getTableName();
            String columnName = col.getColumnName();
            String tablespace = col.getTablespace();

            if (!checkedTables.contains(tableName)) {
                checkedTables.add(tableName);
                if (!isValidNaming(tableName)) {
                    if (!isIgnored(ignoreRules, tableName, null, DataGovernanceConstants.ISSUE_TYPE_NAMING_CONVENTION)) {
                        QualityIssue issue = new QualityIssue();
                        issue.setTableOwner( resolveOwner(tableName));
                        issue.setTableName( tableName);
                        issue.setTablespaceName( tablespace);
                        issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_NAMING_CONVENTION);
                        issue.setColumnName( null);
                        issue.setRuleName( "表命名规范");
                        issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_NAMING_CONVENTION);
                        issue.setSeverity( severity);
                        issue.setDescription( "表名 " + tableName + " 不符合大写下划线命名规范");
                        issue.setSuggestion( "建议将表名修改为大写下划线格式，如 " + toUpperUnderscore(tableName));
                        issues.add(issue);
                    }
                }
            }

            if (!isValidNaming(columnName)) {
                if (!isIgnored(ignoreRules, tableName, columnName, DataGovernanceConstants.ISSUE_TYPE_NAMING_CONVENTION)) {
                    QualityIssue issue = new QualityIssue();
                    issue.setTableOwner( resolveOwner(tableName));
                    issue.setTableName( tableName);
                    issue.setTablespaceName( tablespace);
                    issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_NAMING_CONVENTION);
                    issue.setColumnName( columnName);
                    issue.setRuleName( "列命名规范");
                    issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_NAMING_CONVENTION);
                    issue.setSeverity( severity);
                    issue.setDescription( "列名 " + columnName + " 不符合大写下划线命名规范");
                    issue.setSuggestion( "建议将列名修改为大写下划线格式，如 " + toUpperUnderscore(columnName));
                    issues.add(issue);
                }
            }
        }
        return issues;
    }

    /**
     * 【S1】缺少主键检查（表级）。
     *
     * <p>修复背景：监控条目 {@code CHECK_ITEMS} 早已声明 MISSING_PRIMARY_KEY（567 条表级条目），
     * 但规则表无对应 {@code RULE_TYPE}，引擎 {@code ruleMap.get()} 取不到规则而<b>静默不执行</b>。
     * 本次补齐实现，使其真正生效。</p>
     *
     * <p>判定与范围：取「受控范围内无主键表清单」，再只对 {@code ruleColumns} 出现过的表报告
     * —— 即严格遵循「监控条目声明什么就查什么」，没配的表不会产出问题。</p>
     *
     * @param ruleColumns 已过「范围 → 规则 → 条目声明」三重过滤的列
     * @param ignoreRules 忽略规则
     * @param severity    严重级（来自规则表）
     * @return 问题列表
     */
    private List<QualityIssue> checkMissingPrimaryKey(
            List<AllColumnsInfo> ruleColumns, List<QCIgnoreRule> ignoreRules, String severity) {
        log.debug("执行缺少主键检查");
        Set<String> noPkTables = new HashSet<>();
        List<Map<String, Object>> rows = qualityCheckDao.findTablesWithoutPrimaryKey(null);
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String tn = strVal(row.get("tableName"));
                if (tn != null) {
                    noPkTables.add(tn.toUpperCase());
                }
            }
        }

        Set<String> checkedTables = new HashSet<>();
        List<QualityIssue> issues = new ArrayList<>();
        for (AllColumnsInfo col : ruleColumns) {
            String tableName = col.getTableName();
            if (tableName == null || !checkedTables.add(tableName)) {
                continue;
            }
            if (!noPkTables.contains(tableName.toUpperCase())) {
                continue;
            }
            if (isIgnored(ignoreRules, tableName, null, DataGovernanceConstants.ISSUE_TYPE_MISSING_PRIMARY_KEY)) {
                continue;
            }
            QualityIssue issue = new QualityIssue();
            issue.setTableOwner(resolveOwner(tableName));
            issue.setTableName(tableName);
            issue.setTablespaceName(col.getTablespace());
            issue.setIssueType(DataGovernanceConstants.ISSUE_TYPE_MISSING_PRIMARY_KEY);
            issue.setColumnName(null);
            issue.setRuleName("缺少主键");
            issue.setRuleType(DataGovernanceConstants.ISSUE_TYPE_MISSING_PRIMARY_KEY);
            issue.setSeverity(severity);
            issue.setDescription("表 " + tableName + " 未定义主键约束");
            issue.setSuggestion("建议为该表添加主键（ALTER TABLE " + schemaOf(col) + "\"" + tableName
                    + "\" ADD PRIMARY KEY(...)），主键是数据唯一性与引用完整性的基础");
            issues.add(issue);
        }
        log.debug("缺少主键检查完成：候选无主键表 {} 张，命中 {}", noPkTables.size(), issues.size());
        return issues;
    }

    /**
     * 【S1】缺少注释检查（表级）。
     *
     * <p>与 {@link #checkMissingPrimaryKey} 同批修复；当前仅做<b>表级</b>注释缺失，
     * 列级注释缺失因问题量级过大（574 表 × 平均十余列）暂不纳入。</p>
     *
     * @param ruleColumns 已过三重过滤的列
     * @param ignoreRules 忽略规则
     * @param severity    严重级
     * @return 问题列表
     */
    private List<QualityIssue> checkMissingComment(
            List<AllColumnsInfo> ruleColumns, List<QCIgnoreRule> ignoreRules, String severity) {
        log.debug("执行缺少注释检查");
        Set<String> noCommentTables = new HashSet<>();
        List<Map<String, Object>> rows = qualityCheckDao.findTablesWithoutComment(null);
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                String tn = strVal(row.get("tableName"));
                if (tn != null) {
                    noCommentTables.add(tn.toUpperCase());
                }
            }
        }

        Set<String> checkedTables = new HashSet<>();
        List<QualityIssue> issues = new ArrayList<>();
        for (AllColumnsInfo col : ruleColumns) {
            String tableName = col.getTableName();
            if (tableName == null || !checkedTables.add(tableName)) {
                continue;
            }
            if (!noCommentTables.contains(tableName.toUpperCase())) {
                continue;
            }
            if (isIgnored(ignoreRules, tableName, null, DataGovernanceConstants.ISSUE_TYPE_MISSING_COMMENT)) {
                continue;
            }
            QualityIssue issue = new QualityIssue();
            issue.setTableOwner(resolveOwner(tableName));
            issue.setTableName(tableName);
            issue.setTablespaceName(col.getTablespace());
            issue.setIssueType(DataGovernanceConstants.ISSUE_TYPE_MISSING_COMMENT);
            issue.setColumnName(null);
            issue.setRuleName("缺少注释");
            issue.setRuleType(DataGovernanceConstants.ISSUE_TYPE_MISSING_COMMENT);
            issue.setSeverity(severity);
            issue.setDescription("表 " + tableName + " 未定义表注释");
            issue.setSuggestion("建议补充表注释（COMMENT ON TABLE " + schemaOf(col) + "\"" + tableName
                    + "\" IS '业务说明'），注释是数据资产可理解性的基础");
            issues.add(issue);
        }
        log.debug("缺少注释检查完成：候选无注释表 {} 张，命中 {}", noCommentTables.size(), issues.size());
        return issues;
    }

    private List<QualityIssue> checkTypeMismatch(
            List<AllColumnsInfo> allColumns, List<RelationConfig> allRelations,
            List<QCIgnoreRule> ignoreRules, String severity) {
        log.debug("执行类型不匹配检查");
        Map<String, String> columnTypeMap = new HashMap<>();
        for (AllColumnsInfo col : allColumns) {
            columnTypeMap.put(col.getTableName() + "." + col.getColumnName(), col.getDataType());
        }

        List<RelationConfig> approvedRelations = getApprovedRelations(allRelations);
        List<QualityIssue> issues = new ArrayList<>();

        for (RelationConfig rel : approvedRelations) {
            String childTable = rel.getChildTable();
            String childColumn = rel.getChildColumn();
            String parentTable = rel.getParentTable();
            String parentColumn = rel.getParentColumn();
            String childTablespace = rel.getChildTablespace();

            String childType = columnTypeMap.get(childTable + "." + childColumn);
            String parentType = columnTypeMap.get(parentTable + "." + parentColumn);
            if (childType == null || parentType == null) continue;

            if (!isTypeExactMatch(childType, parentType)) {
                if (!isIgnored(ignoreRules, childTable, childColumn, DataGovernanceConstants.ISSUE_TYPE_TYPE_MISMATCH)) {
                    QualityIssue issue = new QualityIssue();
                    issue.setTableOwner( resolveOwner(childTable));
                    issue.setTableName( childTable);
                    issue.setTablespaceName( childTablespace);
                    issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_TYPE_MISMATCH);
                    issue.setColumnName( childColumn);
                    issue.setRuleName( "类型不匹配");
                    issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_TYPE_MISMATCH);
                    issue.setSeverity( severity);
                    issue.setDescription( "子表字段 " + childTable + "." + childColumn + "(" + childType + ") 与父表字段 " + parentTable + "." + parentColumn + "(" + parentType + ") 数据类型不一致");
                    issue.setSuggestion( "建议检查并统一外键字段与主键字段的数据类型");
                    issues.add(issue);
                }
            }
        }
        return issues;
    }

    private List<QualityIssue> checkOrphanTable(
            List<RelationConfig> allRelations, List<QCIgnoreRule> ignoreRules, String severity) {
        log.debug("执行孤立表检查");
        List<TableInfo> allTablesWithTablespace = qualityCheckDao.getAllTablesWithTablespace(null);
        Set<String> relatedTables = getRelatedTables(allRelations);
        List<QualityIssue> issues = new ArrayList<>();

        for (TableInfo tableInfo : allTablesWithTablespace) {
            String tableName = tableInfo.getTableName();
            String tablespace = tableInfo.getTablespace();

            if (!relatedTables.contains(tableName)) {
                if (!isIgnored(ignoreRules, tableName, null, DataGovernanceConstants.ISSUE_TYPE_ORPHAN_TABLE)) {
                    QualityIssue issue = new QualityIssue();
                    issue.setTableOwner( resolveOwner(tableName));
                    issue.setTableName( tableName);
                    issue.setTablespaceName( tablespace);
                    issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_ORPHAN_TABLE);
                    issue.setColumnName( null);
                    issue.setRuleName( "孤立表");
                    issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_ORPHAN_TABLE);
                    issue.setSeverity( severity);
                    issue.setDescription( "表 " + tableName + " 没有任何关系配置（既不作为子表也不作为父表）");
                    issue.setSuggestion( "建议检查该表是否需要配置外键关系");
                    issues.add(issue);
                }
            }
        }
        return issues;
    }

    // ======================== V3.0.2 新增检查方法 ========================

    /**
     * 自定义 SQL 规则：执行用户编写的 SELECT，返回的每一行视为一个违规项。
     * SQL 必须以 SELECT 开头，防止 DDL/DML 注入风险。
     */
    private List<QualityIssue> checkCustomSql(QualityRule rule, List<QCIgnoreRule> ignoreRules, String severity) {
        List<QualityIssue> issues = new ArrayList<>();
        String sql = rule.getCustomSql();
        if (sql == null || sql.trim().isEmpty()) {
            // 配置错误不能当成“0 违规”静默跳过，交由上层计入失败规则
            throw new DataGovernanceException("CUSTOM_SQL 规则 [" + rule.getRuleName() + "] 未配置 SQL");
        }
        String trimmed = sql.trim();
        if (!trimmed.toUpperCase().startsWith("SELECT")) {
            throw new DataGovernanceException("CUSTOM_SQL 规则 [" + rule.getRuleName()
                    + "] 的 SQL 必须以 SELECT 开头，当前: "
                    + trimmed.substring(0, Math.min(50, trimmed.length())));
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(trimmed);
            for (Map<String, Object> row : rows) {
                // 尝试从结果集中提取 TABLE_NAME / COLUMN_NAME 作为上下文
                String tableName = getStrOrNull(row, "TABLE_NAME");
                String columnName = getStrOrNull(row, "COLUMN_NAME");

                // 如果结果集只有一列，把列名作为 refTable，值作为描述
                if (row.size() == 1) {
                    for (Map.Entry<String, Object> entry : row.entrySet()) {
                        tableName = (tableName == null) ? entry.getKey() : tableName;
                        break;
                    }
                }

                QualityIssue issue = new QualityIssue();
                issue.setTableOwner( resolveOwner(tableName));
                issue.setTableName( tableName != null ? tableName : "UNKNOWN");
                issue.setTablespaceName( "");
                issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_CUSTOM_SQL);
                issue.setColumnName( columnName);
                issue.setRuleName( rule.getRuleName());
                issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_CUSTOM_SQL);
                issue.setSeverity( severity);
                issue.setDescription( "自定义SQL规则 [" + rule.getRuleName() + "] 检测到违规: " + row.toString());
                issue.setSuggestion( "请根据业务逻辑检查该记录");
                issues.add(issue);
            }
            log.info("CUSTOM_SQL 规则 [{}] 执行完成，发现 {} 个违规", rule.getRuleName(), rows.size());
        } catch (Exception e) {
            // 2026-11-06：原实现只打日志并返回空列表 → 看板显示“0 问题”，缺陷被完全隐藏。
            // 改为抛出，由 runQualityCheck 计入失败规则并写入任务失败原因。
            log.error("CUSTOM_SQL 规则 [{}] 执行失败: {}", rule.getRuleName(), e.getMessage(), e);
            throw new DataGovernanceException(
                    "CUSTOM_SQL 规则 [" + rule.getRuleName() + "] 执行失败：" + e.getMessage(), e);
        }
        return issues;
    }

    /**
     * 空值率规则：检查匹配列的 NULL 占比是否超过阈值。
     * THRESHOLD_CONFIG 格式: {"threshold": 10.0}，表示空值率超过 10% 时报告。
     *
     * <p>（A3）改为使用调用方传入的 {@code ruleColumns}：它已依次经过范围过滤 + 规则过滤 +
     * <b>监控条目声明过滤</b>。原实现内部重新查全量列，导致 A1 的条目驱动对此规则失效。</p>
     */
    private List<QualityIssue> checkNullRate(QualityRule rule, List<AllColumnsInfo> ruleColumns,
            List<QCIgnoreRule> ignoreRules, String severity) {
        List<QualityIssue> issues = new ArrayList<>();
        double threshold = parseThreshold(rule.getThresholdConfig(), 10.0);

        for (AllColumnsInfo col : ruleColumns) {
            if (isIgnored(ignoreRules, col.getTableName(), col.getColumnName(),
                    DataGovernanceConstants.ISSUE_TYPE_NULL_RATE)) continue;
            try {
                String safeOwner = schemaOf(col);
                String safeTable = col.getTableName().toUpperCase();
                String safeCol = col.getColumnName().toUpperCase();
                String query = "SELECT ROUND(SUM(CASE WHEN \"" + safeCol
                        + "\" IS NULL THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2) AS NULL_PCT FROM "
                        + safeOwner + ".\"" + safeTable + "\"";
                List<Map<String, Object>> result = jdbcTemplate.queryForList(query);
                if (!result.isEmpty() && result.get(0).get("NULL_PCT") != null) {
                    double nullPct = ((Number) result.get(0).get("NULL_PCT")).doubleValue();
                    if (nullPct > threshold) {
                        QualityIssue issue = new QualityIssue();
                        issue.setTableOwner( resolveOwner(col.getTableName()));
                        issue.setTableName( col.getTableName());
                        issue.setTablespaceName( col.getTablespace());
                        issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_NULL_RATE);
                        issue.setColumnName( col.getColumnName());
                        issue.setRuleName( rule.getRuleName());
                        issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_NULL_RATE);
                        issue.setSeverity( severity);
                        issue.setDescription( "字段 " + col.getTableName() + "." + col.getColumnName()
                                + " 空值率 " + nullPct + "% 超过阈值 " + threshold + "%");
                        issue.setSuggestion( "建议检查数据完整性，空值率过高可能影响业务分析");
                        issues.add(issue);
                    }
                }
            } catch (Exception e) {
                log.warn("NULL_RATE 检查 [{}].[{}] 失败: {}", col.getTableName(), col.getColumnName(), e.getMessage());
            }
        }
        return issues;
    }

    /**
     * 重复率规则：检查匹配列的重复值占比是否超过阈值。
     * THRESHOLD_CONFIG 格式: {"threshold": 5.0}，表示重复率超过 5% 时报告。
     *
     * <p>（A3）改为使用调用方传入的 {@code ruleColumns}（已含监控条目声明过滤）。</p>
     */
    private List<QualityIssue> checkDuplicateRate(QualityRule rule, List<AllColumnsInfo> ruleColumns,
            List<QCIgnoreRule> ignoreRules, String severity) {
        List<QualityIssue> issues = new ArrayList<>();
        double threshold = parseThreshold(rule.getThresholdConfig(), 5.0);

        for (AllColumnsInfo col : ruleColumns) {
            if (col.getDataType() != null) {
                String dt = col.getDataType().toUpperCase();
                if (dt.startsWith("CLOB") || dt.startsWith("BLOB") || dt.startsWith("LONG")) continue;
            }
            if (isIgnored(ignoreRules, col.getTableName(), col.getColumnName(),
                    DataGovernanceConstants.ISSUE_TYPE_DUPLICATE_RATE)) continue;
            try {
                String safeOwner = schemaOf(col);
                String safeTable = col.getTableName().toUpperCase();
                String safeCol = col.getColumnName().toUpperCase();
                String query = "SELECT ROUND((COUNT(*) - COUNT(DISTINCT \"" + safeCol
                        + "\")) * 100.0 / NULLIF(COUNT(*), 0), 2) AS DUP_RATE FROM "
                        + safeOwner + ".\"" + safeTable + "\"";
                List<Map<String, Object>> result = jdbcTemplate.queryForList(query);
                if (!result.isEmpty() && result.get(0).get("DUP_RATE") != null) {
                    double dupRate = ((Number) result.get(0).get("DUP_RATE")).doubleValue();
                    if (dupRate > threshold) {
                        QualityIssue issue = new QualityIssue();
                        issue.setTableOwner( resolveOwner(col.getTableName()));
                        issue.setTableName( col.getTableName());
                        issue.setTablespaceName( col.getTablespace());
                        issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_DUPLICATE_RATE);
                        issue.setColumnName( col.getColumnName());
                        issue.setRuleName( rule.getRuleName());
                        issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_DUPLICATE_RATE);
                        issue.setSeverity( severity);
                        issue.setDescription( "字段 " + col.getTableName() + "." + col.getColumnName()
                                + " 重复率 " + dupRate + "% 超过阈值 " + threshold + "%");
                        issue.setSuggestion( "建议检查该字段是否为主键或唯一键，或考虑去重清洗");
                        issues.add(issue);
                    }
                }
            } catch (Exception e) {
                log.warn("DUPLICATE_RATE 检查 [{}].[{}] 失败: {}", col.getTableName(), col.getColumnName(), e.getMessage());
            }
        }
        return issues;
    }

    /**
     * 值域规则（A3 增强）：支持「范围」与「枚举」两类值域依据。
     *
     * <p><b>依据优先级</b>：规则 {@code THRESHOLD_CONFIG} &gt; 字段绑定数据标准；两者皆无则跳过该字段
     * （没有依据就不检查，与 A1/A2 一致）。</p>
     *
     * <ul>
     *   <li>规则配置：{@code {"min":0,"max":100}}（范围）或 {@code {"enum":["A","B"]}}（枚举），
     *       可附 {@code "threshold"} 作为不合格率上限(%)，默认 0</li>
     *   <li>标准依据：取 {@code DATA_STANDARD_ITEM}，{@code ENUM_VALUES}（JSON 数组，如 {@code ["1","0"]}）
     *       优先；无枚举时用 {@code MIN_VALUE / MAX_VALUE}</li>
     * </ul>
     *
     * <p>空值不计入超范围（空值归 NULL_RATE 负责）；逐列 try-catch 降级。</p>
     */
    private List<QualityIssue> checkValueRange(QualityRule rule, List<AllColumnsInfo> ruleColumns,
            List<QCIgnoreRule> ignoreRules, String severity, StandardFieldIndex stdIndex) {
        List<QualityIssue> issues = new ArrayList<>();

        // ---- 规则级依据（可选，作为全局兜底）----
        Double ruleMin = null;
        Double ruleMax = null;
        List<String> ruleEnum = null;
        double threshold = 0.0;
        String configStr = rule.getThresholdConfig();
        if (configStr != null && !configStr.trim().isEmpty()) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> config = objectMapper.readValue(configStr, Map.class);
                ruleMin = numVal(config.get("min"));
                ruleMax = numVal(config.get("max"));
                Object enumObj = config.get("enum") != null ? config.get("enum") : config.get("values");
                ruleEnum = toStrList(enumObj);
                Double t = numVal(config.get("threshold"));
                if (t != null) {
                    threshold = t;
                }
            } catch (Exception e) {
                log.error("VALUE_RANGE 规则 [{}] 配置JSON解析失败: {}", rule.getRuleName(), e.getMessage());
            }
        }

        int skippedNoBasis = 0;
        for (AllColumnsInfo col : ruleColumns) {
            if (col.getColumnName() == null || col.getTableName() == null) {
                continue;
            }
            if (isIgnored(ignoreRules, col.getTableName(), col.getColumnName(),
                    DataGovernanceConstants.ISSUE_TYPE_VALUE_RANGE)) {
                continue;
            }

            // ---- 依据解析：规则级 > 标准级 ----
            Double minVal = ruleMin;
            Double maxVal = ruleMax;
            List<String> enums = ruleEnum;
            String basisSource = (minVal != null || maxVal != null || enums != null) ? "规则" : null;
            String stdName = null;
            if (enums == null && minVal == null && maxVal == null && stdIndex != null) {
                StandardFieldRule std = stdIndex.get(col.getTablespace(), col.getTableName(), col.getColumnName());
                if (std != null) {
                    stdName = std.getStandardName();
                    enums = parseEnumValues(std.getEnumValues());
                    if (enums == null) {
                        minVal = std.getMinValue();
                        maxVal = std.getMaxValue();
                    }
                    if (enums != null || minVal != null || maxVal != null) {
                        basisSource = "标准" + (stdName == null ? "" : "「" + stdName + "」");
                    }
                }
            }
            if (enums == null && minVal == null && maxVal == null) {
                skippedNoBasis++;
                continue;
            }

            boolean numeric = isNumericType(col.getDataType());
            if (enums == null && !numeric) {
                continue;   // 范围依据只对数值列有意义
            }
            try {
                String safeOwner = schemaOf(col);
                String safeTable = col.getTableName().toUpperCase();
                String safeCol = col.getColumnName().toUpperCase();
                String colRef = "\"" + safeCol + "\"";
                String badCond;
                String basisDesc;
                if (enums != null && !enums.isEmpty()) {
                    boolean allNumeric = areAllNumeric(enums);
                    String expr = (numeric && allNumeric) ? colRef : "TO_CHAR(" + colRef + ")";
                    badCond = colRef + " IS NOT NULL AND " + expr + " NOT IN (" + enumSqlList(enums, numeric, allNumeric) + ")";
                    basisDesc = "不在枚举值域 " + enums;
                } else {
                    StringBuilder cond = new StringBuilder(colRef + " IS NOT NULL AND (");
                    if (minVal != null) {
                        cond.append(colRef).append(" < ").append(minVal);
                    }
                    if (maxVal != null) {
                        if (minVal != null) {
                            cond.append(" OR ");
                        }
                        cond.append(colRef).append(" > ").append(maxVal);
                    }
                    cond.append(")");
                    badCond = cond.toString();
                    basisDesc = "超出范围 " + (minVal != null ? "[" + minVal : "(-∞")
                            + ", " + (maxVal != null ? maxVal + "]" : "+∞)");
                }

                String query = "SELECT COUNT(*) AS TOTAL, SUM(CASE WHEN " + badCond
                        + " THEN 1 ELSE 0 END) AS BAD FROM " + safeOwner + ".\"" + safeTable + "\"";
                List<Map<String, Object>> res = jdbcTemplate.queryForList(query);
                if (res.isEmpty()) {
                    continue;
                }
                Double totalObj = numVal(res.get(0).get("TOTAL"));
                Double badObj = numVal(res.get(0).get("BAD"));
                long total = totalObj == null ? 0L : totalObj.longValue();
                long bad = badObj == null ? 0L : badObj.longValue();
                if (total <= 0 || bad <= 0) {
                    continue;
                }
                double badRate = Math.round(bad * 10000.0 / total) / 100.0;
                if (badRate <= threshold) {
                    continue;
                }
                QualityIssue issue = new QualityIssue();
                issue.setTableOwner(resolveOwner(col.getTableName()));
                issue.setTableName(col.getTableName());
                issue.setTablespaceName(col.getTablespace());
                issue.setIssueType(DataGovernanceConstants.ISSUE_TYPE_VALUE_RANGE);
                issue.setColumnName(col.getColumnName());
                issue.setRuleName(rule.getRuleName());
                issue.setRuleType(DataGovernanceConstants.ISSUE_TYPE_VALUE_RANGE);
                issue.setSeverity(severity);
                issue.setDescription("字段 " + col.getTableName() + "." + col.getColumnName()
                        + " 有 " + bad + " 行" + basisDesc + "（不合格率 " + badRate + "% 超过阈值 " + threshold + "%）");
                issue.setSuggestion("建议核对"
                        + (stdName == null ? "该字段的值域约束" : "数据标准「" + stdName + "」的值域约束")
                        + "，清洗越界数据（依据来源：" + basisSource + "）");
                issues.add(issue);
            } catch (Exception e) {
                log.warn("VALUE_RANGE 检查 [{}].[{}] 失败: {}", col.getTableName(), col.getColumnName(), e.getMessage());
            }
        }
        if (skippedNoBasis > 0) {
            log.info("VALUE_RANGE 规则 [{}]：{} 个字段无值域依据（规则未配且标准未定义），已跳过",
                    rule.getRuleName(), skippedNoBasis);
        }
        log.info("VALUE_RANGE 规则 [{}] 执行完成，发现 {} 个问题", rule.getRuleName(), issues.size());
        return issues;
    }

    /** 判断是否数值型列 */
    private boolean isNumericType(String dataType) {
        if (dataType == null) {
            return false;
        }
        String d = dataType.toUpperCase();
        return d.startsWith("NUMBER") || d.startsWith("INTEGER") || d.startsWith("INT")
                || d.startsWith("FLOAT") || d.startsWith("DOUBLE") || d.startsWith("DECIMAL")
                || d.startsWith("NUMERIC") || d.startsWith("BINARY_FLOAT") || d.startsWith("BINARY_DOUBLE");
    }

    /** Object → List&lt;String&gt;（null/空返回 null） */
    private List<String> toStrList(Object o) {
        if (o == null) {
            return null;
        }
        List<String> out = new ArrayList<>();
        if (o instanceof List) {
            for (Object item : (List<?>) o) {
                if (item == null) {
                    continue;
                }
                String s = String.valueOf(item).trim();
                if (!s.isEmpty()) {
                    out.add(s);
                }
            }
        } else {
            String s = String.valueOf(o).trim();
            if (!s.isEmpty()) {
                out.add(s);
            }
        }
        return out.isEmpty() ? null : out;
    }

    /**
     * 解析标准条目的枚举值域（ENUM_VALUES）。
     * 兼容 JSON 数组（{@code ["1","0"]}，标准条目的既定格式）与逗号分隔（{@code 1,0}）。
     *
     * @return 枚举值列表；无有效值返回 null
     */
    private List<String> parseEnumValues(String enumValues) {
        if (enumValues == null || enumValues.trim().isEmpty()) {
            return null;
        }
        String s = enumValues.trim();
        if (s.startsWith("[")) {
            try {
                @SuppressWarnings("unchecked")
                List<Object> parsed = objectMapper.readValue(s, List.class);
                return toStrList(parsed);
            } catch (Exception e) {
                log.warn("枚举值域 JSON 解析失败，按逗号分隔处理: {}", e.getMessage());
            }
        }
        List<String> out = new ArrayList<>();
        for (String part : s.split(",")) {
            String v = part.trim().replaceAll("^[\"']|[\"']$", "");
            if (!v.isEmpty()) {
                out.add(v);
            }
        }
        return out.isEmpty() ? null : out;
    }

    /** 枚举值是否全为数字字面量 */
    private boolean areAllNumeric(List<String> values) {
        for (String v : values) {
            if (!v.matches("-?\\d+(\\.\\d+)?")) {
                return false;
            }
        }
        return true;
    }

    /**
     * 生成 SQL IN 列表字面量。
     * 数值列的纯数字枚举直接用裸值（可用索引）；其余加单引号并转义。
     */
    private String enumSqlList(List<String> values, boolean numericColumn, boolean allNumeric) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            String v = values.get(i);
            if (numericColumn && allNumeric) {
                sb.append(v);
            } else {
                sb.append("'").append(v.replace("'", "''")).append("'");
            }
        }
        return sb.toString();
    }

    /**
     * 行数规则：检查匹配表的行数是否超过阈值。
     * THRESHOLD_CONFIG 格式: {"threshold": 10000000}。
     *
     * <p>（A3）改为使用调用方传入的 {@code ruleColumns}（已含监控条目声明过滤）。
     * 表级检查项（如 ROW_COUNT 由表级条目声明）会展开到该表所有列，故按表名去重后只查一次。</p>
     */
    private List<QualityIssue> checkRowCount(QualityRule rule, List<AllColumnsInfo> ruleColumns,
            List<QCIgnoreRule> ignoreRules, String severity) {
        List<QualityIssue> issues = new ArrayList<>();
        long threshold = (long) parseThreshold(rule.getThresholdConfig(), 10000000.0);

        Set<String> checkedTables = new HashSet<>();
        for (AllColumnsInfo col : ruleColumns) {
            String tableName = col.getTableName();
            if (checkedTables.contains(tableName)) continue;
            checkedTables.add(tableName);
            if (isIgnored(ignoreRules, tableName, null, DataGovernanceConstants.ISSUE_TYPE_ROW_COUNT)) continue;
            try {
                String safeOwner = schemaOf(col);
                String safeTable = tableName.toUpperCase();
                String query = "SELECT COUNT(*) AS CNT FROM " + safeOwner + ".\"" + safeTable + "\"";
                List<Map<String, Object>> result = jdbcTemplate.queryForList(query);
                if (!result.isEmpty() && result.get(0).get("CNT") != null) {
                    long cnt = ((Number) result.get(0).get("CNT")).longValue();
                    if (cnt > threshold) {
                        QualityIssue issue = new QualityIssue();
                        issue.setTableOwner( resolveOwner(tableName));
                        issue.setTableName( tableName);
                        issue.setTablespaceName( col.getTablespace());
                        issue.setIssueType( DataGovernanceConstants.ISSUE_TYPE_ROW_COUNT);
                        issue.setColumnName( null);
                        issue.setRuleName( rule.getRuleName());
                        issue.setRuleType( DataGovernanceConstants.ISSUE_TYPE_ROW_COUNT);
                        issue.setSeverity( severity);
                        issue.setDescription( "表 " + tableName + " 行数 " + cnt
                                + " 超过阈值 " + threshold);
                        issue.setSuggestion( "建议评估该表是否需要归档或分表");
                        issues.add(issue);
                    }
                }
            } catch (Exception e) {
                log.warn("ROW_COUNT 检查 [{}] 失败: {}", tableName, e.getMessage());
            }
        }
        return issues;
    }

    // ======================== 【A4】量级突变（基于表行数快照） ========================

    /**
     * 加载表行数快照对（A4）：{@code 表名(大写) → [基准行数, 最新行数]}。
     *
     * <p>失败或无数据时返回空 Map（fail-safe）：没有比较基准就跳过检查，不产生噪声。</p>
     *
     * @return 具备两次有值快照的表 → [基准, 最新]
     */
    private Map<String, long[]> loadSnapshotPairs() {
        Map<String, long[]> pairs = new HashMap<>();
        try {
            List<Map<String, Object>> rows = qualityCheckDao.findRecentSnapshotPairs();
            if (rows == null || rows.isEmpty()) {
                log.info("表行数快照对为空（NUM_ROWS 均无值），量级突变检查无可比较基准，跳过");
                return pairs;
            }
            for (Map<String, Object> row : rows) {
                String table = strVal(row.get("tableName"));
                Double numRows = numVal(row.get("numRows"));
                Double rnk = numVal(row.get("rnk"));
                if (table == null || numRows == null || rnk == null) {
                    continue;
                }
                String key = table.toUpperCase();
                long[] pair = pairs.get(key);
                if (pair == null) {
                    pair = new long[]{-1L, -1L};
                    pairs.put(key, pair);
                }
                if (rnk.intValue() == 1) {
                    pair[1] = numRows.longValue();      // 最新快照
                } else if (rnk.intValue() == 2) {
                    pair[0] = numRows.longValue();      // 基准快照
                }
            }
            // 只保留「基准与最新都有值」的表
            List<String> incomplete = new ArrayList<>();
            for (Map.Entry<String, long[]> e : pairs.entrySet()) {
                if (e.getValue()[0] < 0 || e.getValue()[1] < 0) {
                    incomplete.add(e.getKey());
                }
            }
            for (String k : incomplete) {
                pairs.remove(k);
            }
            log.info("表行数快照对：{} 张表具备可比较的两次快照", pairs.size());
        } catch (Exception e) {
            log.warn("加载表行数快照对失败，量级突变检查跳过: {}", e.getMessage());
        }
        return pairs;
    }

    /**
     * 量级突变规则（A4）：比较每张表最近两个快照的行数变化。
     *
     * <p><b>判定条件（双门槛）</b>：{@code |变化率| > threshold(%)} <b>且</b>
     * {@code |绝对增量| >= minDelta(行)} —— 后者用于避免小表（几行到几十行）的正常波动被当成突变。</p>
     *
     * <p>THRESHOLD_CONFIG 格式：{@code {"threshold":50,"minDelta":100}}（默认 50% / 100 行）。
     * 基准为 0 的表跳过（从无到有不算"突变"）。整改模式为 L3 仅告警。</p>
     *
     * @return 量级突变问题列表
     */
    private List<QualityIssue> checkVolumeAnomaly(QualityRule rule, List<AllColumnsInfo> ruleColumns,
            List<QCIgnoreRule> ignoreRules, String severity) {
        List<QualityIssue> issues = new ArrayList<>();
        double threshold = parseThreshold(rule.getThresholdConfig(), 50.0);
        long minDelta = parseMinDelta(rule.getThresholdConfig(), 100L);
        Map<String, long[]> pairs = loadSnapshotPairs();
        if (pairs.isEmpty()) {
            return issues;
        }

        Set<String> checkedTables = new HashSet<>();
        for (AllColumnsInfo col : ruleColumns) {
            String tableName = col.getTableName();
            if (tableName == null || !checkedTables.add(tableName)) {
                continue;
            }
            if (isIgnored(ignoreRules, tableName, null, DataGovernanceConstants.ISSUE_TYPE_VOLUME_ANOMALY)) {
                continue;
            }
            long[] pair = pairs.get(tableName.toUpperCase());
            if (pair == null) {
                continue;   // 无两次有值快照，跳过
            }
            long base = pair[0];
            long latest = pair[1];
            if (base <= 0) {
                continue;
            }
            long delta = latest - base;
            double changeRate = Math.round(delta * 10000.0 / base) / 100.0;
            if (Math.abs(changeRate) <= threshold || Math.abs(delta) < minDelta) {
                continue;
            }
            try {
                QualityIssue issue = new QualityIssue();
                issue.setTableOwner(resolveOwner(tableName));
                issue.setTableName(tableName);
                issue.setTablespaceName(col.getTablespace());
                issue.setIssueType(DataGovernanceConstants.ISSUE_TYPE_VOLUME_ANOMALY);
                issue.setColumnName(null);
                issue.setRuleName(rule.getRuleName());
                issue.setRuleType(DataGovernanceConstants.ISSUE_TYPE_VOLUME_ANOMALY);
                issue.setSeverity(severity);
                issue.setDescription("表 " + tableName + " 行数由 " + base + " 变为 " + latest
                        + "（" + (delta > 0 ? "增长 " : "下降 ") + Math.abs(changeRate) + "%），超过阈值 "
                        + threshold + "% 且绝对增量达到 " + minDelta + " 行");
                issue.setSuggestion(delta > 0
                        ? "建议核查该表近期是否有批量导入或异常写入，必要时评估归档/分区"
                        : "建议核查该表是否有批量删除或数据清理，确认是否为预期操作");
                issues.add(issue);
            } catch (Exception e) {
                log.warn("VOLUME_ANOMALY 检查 [{}] 失败: {}", tableName, e.getMessage());
            }
        }
        log.info("VOLUME_ANOMALY 规则 [{}] 执行完成，发现 {} 个问题", rule.getRuleName(), issues.size());
        return issues;
    }

    /** 解析阈值配置中的 minDelta（绝对增量门槛），解析失败用默认值 */
    private long parseMinDelta(String configJson, long defaultVal) {
        if (configJson == null || configJson.trim().isEmpty()) {
            return defaultVal;
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> config = objectMapper.readValue(configJson, Map.class);
            Double v = numVal(config.get("minDelta"));
            return v == null ? defaultVal : v.longValue();
        } catch (Exception e) {
            return defaultVal;
        }
    }

    /**
     * 解析阈值配置 JSON 中的 "threshold" 字段。
     * @param configJson 阈值配置 JSON 字符串
     * @param defaultVal 默认值
     * @return 解析出的阈值，解析失败返回默认值
     */
    private double parseThreshold(String configJson, double defaultVal) {
        if (configJson == null || configJson.trim().isEmpty()) return defaultVal;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> config = objectMapper.readValue(configJson, Map.class);
            if (config.get("threshold") != null) {
                return ((Number) config.get("threshold")).doubleValue();
            }
        } catch (Exception e) {
            log.warn("阈值配置解析失败: {}", e.getMessage());
        }
        return defaultVal;
    }

    /**
     * 从 Map 中安全获取字符串值。
     */
    private String getStrOrNull(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }

    // ======================== 辅助方法 ========================

    private Set<String> getApprovedChildColumns(List<RelationConfig> allRelations) {
        Set<String> result = new HashSet<>();
        for (RelationConfig rel : allRelations) {
            if (DataGovernanceConstants.RELATION_STATUS_APPROVED.equals(rel.getStatus())) {
                String childTable = rel.getChildTable();
                String childColumn = rel.getChildColumn();
                if (childTable != null && childColumn != null) {
                    result.add(childTable + "." + childColumn);
                }
            }
        }
        return result;
    }

    private List<RelationConfig> getApprovedRelations(List<RelationConfig> allRelations) {
        List<RelationConfig> result = new ArrayList<>();
        for (RelationConfig rel : allRelations) {
            if (DataGovernanceConstants.RELATION_STATUS_APPROVED.equals(rel.getStatus())) {
                result.add(rel);
            }
        }
        return result;
    }

    private Set<String> getRelatedTables(List<RelationConfig> allRelations) {
        Set<String> result = new HashSet<>();
        for (RelationConfig rel : allRelations) {
            if (DataGovernanceConstants.RELATION_STATUS_APPROVED.equals(rel.getStatus())) {
                if (rel.getChildTable() != null) result.add(rel.getChildTable());
                if (rel.getParentTable() != null) result.add(rel.getParentTable());
            }
        }
        return result;
    }

    private boolean isTypeExactMatch(String type1, String type2) {
        if (type1 == null || type2 == null) return false;
        String baseType1 = type1.replaceAll("\\(.*\\)", "").trim().toUpperCase();
        String baseType2 = type2.replaceAll("\\(.*\\)", "").trim().toUpperCase();
        return baseType1.equals(baseType2);
    }

    private boolean isIgnored(List<QCIgnoreRule> ignoreRules, String tableName, String columnName, String issueType) {
        if (ignoreRules == null || ignoreRules.isEmpty()) return false;
        for (QCIgnoreRule rule : ignoreRules) {
            if (Objects.equals(tableName, rule.getTableName()) && Objects.equals(issueType, rule.getIssueType())) {
                String ruleColumnName = rule.getColumnName();
                if (ruleColumnName == null || ruleColumnName.trim().isEmpty()) return true;
                if (columnName != null && Objects.equals(ruleColumnName, columnName)) return true;
            }
        }
        return false;
    }

    private boolean isValidNaming(String name) {
        if (name == null || name.isEmpty()) return false;
        return UPPER_UNDERSCORE_PATTERN.matcher(name).matches();
    }

    private String toUpperUnderscore(String name) {
        if (name == null || name.isEmpty()) return name;
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && !Character.isUpperCase(name.charAt(i - 1))) {
                result.append('_');
            }
            result.append(Character.toUpperCase(c));
        }
        return result.toString();
    }

    private List<String> parseFilter(String filter) {
        if (filter == null || filter.trim().isEmpty()) return null;
        return Arrays.asList(filter.split("\\s*,\\s*"));
    }

    public List<AbandonedTableInfo> getAbandonedTables(String tablespace) {
        return qualityCheckDao.findAbandonedTables(tablespace);
    }

    /**
     * 获取IndexRecommendations。
     *
     * @param tablespace String
     *
     * @return List<Map<String, Object>> 结果列表
     */
    public List<Map<String, Object>> getIndexRecommendations(String tablespace) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<String> indexed = qualityCheckDao.getIndexedColumns(tablespace);
        List<String> fkCols = qualityCheckDao.getFKConstraintColumns(tablespace);
        Set<String> indexedSet = new HashSet<>(indexed);
        indexedSet.addAll(fkCols);

        List<AllColumnsInfo> allColumns = qualityCheckDao.getAllColumnsWithTableInfo(tablespace);
        for (AllColumnsInfo col : allColumns) {
            String tableName = col.getTableName();
            String columnName = col.getColumnName();
            if (columnName == null) continue;
            String key = tableName + "." + columnName;
            if (indexedSet.contains(key)) continue;
            String upperCol = columnName.toUpperCase();
            if (upperCol.endsWith("_ID") || upperCol.endsWith("_CODE") || upperCol.endsWith("_NO")) {
                Map<String, Object> rec = new HashMap<>();
                rec.put("tableName", tableName);
                String ts = col.getTablespace();
                rec.put("tablespace", ts != null ? ts : "");
                rec.put("columnName", columnName);
                String suffix = columnName.substring(columnName.length() - 3);
                rec.put("reason", "字段名以" + suffix + "结尾，可能是JOIN查询关键字段");
                String tsPrefix = schemaOf(col);
                tsPrefix = tsPrefix.isEmpty() ? "" : tsPrefix + ".";
                rec.put("ddl", "CREATE INDEX IDX_" + tableName + "_" + columnName + " ON " + tsPrefix + tableName + "(" + columnName + ")");
                result.add(rec);
            }
        }
        return result;
    }

    /**
     * 解析表所属库（真实 owner），用于质量问题记录归属。
     *
     * <p>原实现将当前登录用户写入 TABLE_OWNER，导致问题无法按库区分、无法关联责任人。
     * 本方法基于「表名 → 真实 owner」映射（受控范围取自 QUALITY_MONITOR_SCOPE）解析，
     * 映射首次使用时加载并缓存；加载失败或未命中时回退为操作人，保证功能可用。</p>
     *
     * @param tableName 表名
     * @return 真实 owner；无法解析时返回操作人
     */
    private String resolveOwner(String tableName) {
        if (tableOwnerMap == null) {
            tableOwnerMap = new HashMap<>();
            try {
                List<Map<String, Object>> rows = qualityCheckDao.getTableOwnerList();
                if (rows != null) {
                    for (Map<String, Object> row : rows) {
                        Object name = row.get("tableName");
                        Object owner = row.get("owner");
                        if (name != null && owner != null) {
                            tableOwnerMap.put(String.valueOf(name).toUpperCase(), String.valueOf(owner));
                        }
                    }
                }
                log.info("表 owner 映射加载完成，共 {} 张表", tableOwnerMap.size());
            } catch (Exception e) {
                log.warn("表 owner 映射加载失败，owner 将回退为操作人: {}", e.getMessage());
            }
        }
        if (tableName == null) {
            return getCurrentUser();
        }
        String owner = tableOwnerMap.get(tableName.toUpperCase());
        return owner != null ? owner : getCurrentUser();
    }

    private String getCurrentUser() {
        return systemOperator;
    }
}
