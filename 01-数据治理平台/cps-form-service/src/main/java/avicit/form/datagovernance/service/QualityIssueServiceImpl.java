package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.EntityConvertUtil;
import avicit.form.datagovernance.common.QualityIssueTypeDict;
import avicit.form.datagovernance.common.base.BaseServiceImpl;
import avicit.form.datagovernance.common.constant.QualityIssueStatus;
import avicit.form.datagovernance.dto.QualityIssueMarkFixedRequest;
import avicit.form.datagovernance.dao.QualityFixDao;
import avicit.form.datagovernance.dao.QualityIssueMapper;
import avicit.form.datagovernance.dao.SchemaMonitorDao;
import avicit.form.datagovernance.entity.QualityCheckTask;
import avicit.form.datagovernance.entity.QualityIssue;
import avicit.form.datagovernance.entity.QualityIssueLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.URLDecoder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 质量问题 Service 实现
 *
 * <p>继承 {@link BaseServiceImpl}，自动获得通用 CRUD 实现；
 * 同时通过注入 {@link SchemaMonitorDao} 实现模块自定义业务方法
 * （分页查询、状态变更、统计报表、批量处理等）。</p>
 *
 * <p><b>设计说明</b>：</p>
 * <ul>
 *   <li>通用 CRUD（save/updateById/removeById/getById/list/page）由 BaseServiceImpl
 *       通过 {@link QualityIssueMapper} 提供，本类无需实现。</li>
 *   <li>业务方法仍依赖 SchemaMonitorDao，因为质量问题涉及多表关联查询，
 *       SchemaMonitorDao 提供了丰富的查询能力。</li>
 *   <li>统计报表方法（getQualityStats）内部使用 JdbcTemplate 执行原生 SQL，
 *       以支持 Oracle TRUNC/TO_CHAR 等方言函数。</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
@Service
@DS("lcqd")
public class QualityIssueServiceImpl
        extends BaseServiceImpl<QualityIssueMapper, QualityIssue>
        implements IQualityIssueService {

    private static final Logger log = LoggerFactory.getLogger(QualityIssueServiceImpl.class);

    /** SchemaMonitor DAO，提供质量问题多表关联查询 */
    @Autowired
    private SchemaMonitorDao schemaMonitorDao;

    /** JdbcTemplate，用于执行统计报表的原生 SQL */
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 质量检查任务 Service，用于查询最近检查信息 */
    @Autowired
    private QualityCheckTaskService qualityCheckTaskService;

    /** 质量检查 Service，用于验证问题修复 */
    @Autowired
    private QualityCheckService qualityCheckService;

    /**
     * 整改闭环 DAO —— 仅用于写问题流转日志（QUALITY_ISSUE_LOG）。
     *
     * <p>2026-09-12 新增：本类的状态变更原先完全不落日志，导致「问题明细 → 时间线」
     * 永远是空的（该表历史上只由整改中心写入）。注入的是 DAO 而非 Service，
     * 与 {@link QualityFixService} → {@link QualityCheckService} → 本类 的既有链路不构成环路。</p>
     */
    @Autowired
    private QualityFixDao qualityFixDao;

    /** 查询所有质量问题（Entity 列表） */
    @Override
    public List<QualityIssue> findAllIssues() {
        return schemaMonitorDao.findAllIssues();
    }

    /** 按状态查询质量问题 */
    @Override
    public List<Map<String, Object>> findIssuesByStatus(String status) {
        return EntityConvertUtil.toMapList(schemaMonitorDao.findIssuesByStatus(status));
    }

    /** 分页查询质量问题（Entity 参数） */
    @Override
    public List<Map<String, Object>> getQualityIssuesByPage(QualityIssue entity) {
        return EntityConvertUtil.toMapList(schemaMonitorDao.getQualityIssuesByPage(entity));
    }

    /** 统计问题数量 */
    @Override
    public int countIssues(QualityIssue entity) {
        return schemaMonitorDao.countIssues(entity);
    }

    /**
     * 更新问题状态。
     *
     * <p>P0-7 引入状态机校验：仅拦截非法状态码（拼写错误/未定义值），
     * 不强制业务流转顺序，保证既有前端流程（如"直接修复"）不受影响。
     * 校验通过后写入大写状态码。</p>
     *
     * @param entity 含 id 与目标 status 的问题实体
     * @throws DataGovernanceException 状态为空或不受支持时抛出
     */
    @Override
    public void resolveIssue(QualityIssue entity) {
        if (entity == null || entity.getStatus() == null || entity.getStatus().trim().isEmpty()) {
            throw new DataGovernanceException("问题状态不能为空");
        }
        String status = entity.getStatus().trim().toUpperCase();
        if (!QualityIssueStatus.isSupported(status)) {
            throw new DataGovernanceException("不支持的问题状态：" + entity.getStatus()
                    + "，受支持取值：" + QualityIssueStatus.supportedStatuses());
        }
        // 【2026-09-12】落库前规范化：历史别名 FIXED 归一为 PENDING_VERIFY。
        // 原实现直接写入原始值，会把非规范状态（FIXED）写进库 ——
        // 而 9 态统计 / 未闭环口径 / 状态筛选都按规范名比对，写脏值会导致
        // 「列表显示待复检、但按待复检筛不出来」的不一致。
        entity.setStatus(QualityIssueStatus.canonical(status));
        String fromStatus = currentStatusOf(entity.getId());
        schemaMonitorDao.resolveIssue(entity);
        logStatusChange(entity.getId(), fromStatus, entity.getStatus());
    }

    /** 根据 ID 查询问题详情 */
    @Override
    public Map<String, Object> findIssueById(Long id) {
        return EntityConvertUtil.toMap(schemaMonitorDao.findIssueById(id));
    }

    /** 统计已审批的关系数量 */
    @Override
    public int countApprovedRelation(String tableName, String columnName) {
        return schemaMonitorDao.countApprovedRelation(tableName, columnName);
    }

    /** 统计任意已审批关系数量（表级） */
    @Override
    public int countAnyApprovedRelation(String tableName) {
        return schemaMonitorDao.countAnyApprovedRelation(tableName);
    }

    /**
     * 批量更新问题状态。
     *
     * <p>P0-7 引入状态机校验，与单条更新保持一致：非法状态码直接拒绝，避免脏状态入库。</p>
     *
     * @param ids    问题 ID 列表
     * @param status 目标状态
     * @throws DataGovernanceException 状态为空或不受支持时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void batchResolveIssues(List<Long> ids, String status) {
        if (status == null || status.trim().isEmpty()) {
            throw new DataGovernanceException("问题状态不能为空");
        }
        String normalized = status.trim().toUpperCase();
        if (!QualityIssueStatus.isSupported(normalized)) {
            throw new DataGovernanceException("不支持的问题状态：" + status
                    + "，受支持取值：" + QualityIssueStatus.supportedStatuses());
        }
        // 【2026-09-12】落库前规范化，与单条更新保持一致（FIXED → PENDING_VERIFY）。
        normalized = QualityIssueStatus.canonical(normalized);
        log.info("批量更新问题状态, ids={}, status={}", ids, normalized);

        // 先取原状态用于日志（批量查一次，避免逐条往返）
        Map<Long, String> before = new LinkedHashMap<Long, String>();
        if (ids != null && !ids.isEmpty()) {
            try {
                StringBuilder ph = new StringBuilder();
                for (int i = 0; i < ids.size(); i++) {
                    ph.append(i == 0 ? "?" : ",?");
                }
                for (Map<String, Object> row : jdbcTemplate.queryForList(
                        "SELECT ID AS \"id\", STATUS AS \"status\" FROM DG_QUALITY_ISSUE WHERE ID IN (" + ph + ")",
                        ids.toArray())) {
                    before.put(longVal(row.get("id")), str(row.get("status")));
                }
            } catch (Exception e) {
                log.warn("批量变更前查原状态失败（日志的 fromStatus 将为空）: {}", e.getMessage());
            }
        }

        schemaMonitorDao.batchResolveIssues(ids, normalized);

        if (ids != null) {
            for (Long id : ids) {
                logStatusChange(id, before.get(id), normalized);
            }
        }
    }

    // ========== Controller 兼容方法 ==========

    /** 分页查询问题列表（Controller 兼容方法） */
    @Override
    public List<Map<String, Object>> listIssues(String status, String tableName, String ruleName,
                                                String issueType, String tablespace, String keyword,
                                                String rootCauseKey, Long taskId, Long firstTaskId,
                                                int pageNum, int pageSize) {
        QualityIssue entity = new QualityIssue();
        if (status != null && !status.isEmpty()) entity.setStatus(status);
        if (tableName != null && !tableName.isEmpty()) entity.setTableName(tableName);
        if (ruleName != null && !ruleName.isEmpty()) entity.setRuleName(ruleName);
        if (issueType != null && !issueType.isEmpty()) entity.setIssueType(issueType);
        if (tablespace != null && !tablespace.isEmpty()) entity.setTablespace(tablespace);
        if (keyword != null && !keyword.isEmpty()) entity.setKeyword(keyword);
        // 问题族下钻：按根因键精确过滤（问题类型@所属库）。
        // 注意不能用 tablespace 参数代替 —— rootCauseKey 里的库标识是 TABLE_OWNER，
        // 而 tablespace 过滤的是 TABLESPACE_NAME，二者不等值（如 CPS5ALL vs CPS5_ALL）。
        if (rootCauseKey != null && !rootCauseKey.isEmpty()) entity.setRootCauseKey(rootCauseKey);
        // 方案A：按检查任务过滤 —— taskId 落到 LAST_TASK_ID（"该任务最近命中了哪些问题"）
        if (taskId != null) entity.setLastTaskId(taskId);
        if (firstTaskId != null) entity.setFirstTaskId(firstTaskId);
        entity.setPageNum(pageNum);
        entity.setPageSize(pageSize);
        return EntityConvertUtil.toMapList(schemaMonitorDao.getQualityIssuesByPage(entity));
    }

    /** 统计问题数量（Controller 兼容方法） */
    @Override
    public int countIssues(String status, String tableName, String ruleName,
                           String issueType, String tablespace, String keyword, String rootCauseKey,
                           Long taskId, Long firstTaskId) {
        QualityIssue entity = new QualityIssue();
        if (status != null && !status.isEmpty()) entity.setStatus(status);
        if (tableName != null && !tableName.isEmpty()) entity.setTableName(tableName);
        if (ruleName != null && !ruleName.isEmpty()) entity.setRuleName(ruleName);
        if (issueType != null && !issueType.isEmpty()) entity.setIssueType(issueType);
        if (tablespace != null && !tablespace.isEmpty()) entity.setTablespace(tablespace);
        if (keyword != null && !keyword.isEmpty()) entity.setKeyword(keyword);
        if (rootCauseKey != null && !rootCauseKey.isEmpty()) entity.setRootCauseKey(rootCauseKey);
        if (taskId != null) entity.setLastTaskId(taskId);
        if (firstTaskId != null) entity.setFirstTaskId(firstTaskId);
        return schemaMonitorDao.countIssues(entity);
    }

    /** 按表名分页查询问题 */
    @Override
    public List<Map<String, Object>> listIssuesByTable(String tableName, int pageNum, int pageSize) {
        QualityIssue entity = new QualityIssue();
        if (tableName != null && !tableName.isEmpty()) entity.setTableName(tableName);
        entity.setPageNum(pageNum);
        entity.setPageSize(pageSize);
        return EntityConvertUtil.toMapList(schemaMonitorDao.getQualityIssuesByPage(entity));
    }

    /** 按表名统计问题数量 */
    @Override
    public int countIssuesByTable(String tableName) {
        QualityIssue entity = new QualityIssue();
        if (tableName != null && !tableName.isEmpty()) entity.setTableName(tableName);
        return schemaMonitorDao.countIssues(entity);
    }

    /** 获取问题详情 */
    @Override
    public Map<String, Object> getIssueDetail(Long id) {
        return findIssueById(id);
    }

    /**
     * 验证问题修复
     *
     * <p>如果问题状态为 IGNORED，直接通过验证；
     * 如果问题状态为 FIXED，重新执行该问题对应的检查规则，验证问题是否真正解决；
     * 其他状态不通过验证。</p>
     */
    @Override
    public Map<String, Object> verifyIssueFix(Long id) {
        Map<String, Object> result = new HashMap<>();
        Map<String, Object> issue = findIssueById(id);
        if (issue == null) {
            result.put("verified", false);
            result.put("reason", "问题不存在");
            return result;
        }
        Object statusObj = issue.get("STATUS");
        if (statusObj == null) statusObj = issue.get("status");
        String status = statusObj != null ? statusObj.toString() : "";

        // IGNORED 状态直接通过
        if ("IGNORED".equalsIgnoreCase(status)) {
            result.put("verified", true);
            result.put("reason", "问题已忽略，无需验证");
            return result;
        }

        // 非 FIXED 状态不通过
        if (!"FIXED".equalsIgnoreCase(status)) {
            result.put("verified", false);
            result.put("reason", "问题状态非已修复，当前状态: " + status);
            return result;
        }

        // FIXED 状态：重新执行该问题对应的检查规则，验证问题是否真正解决
        String issueType = getStrField(issue, "ISSUE_TYPE", "issueType");
        String tableName = getStrField(issue, "TABLE_NAME", "tableName");
        String columnName = getStrField(issue, "COLUMN_NAME", "columnName");

        try {
            boolean stillPresent = qualityCheckService.isIssueStillPresent(issueType, tableName, columnName);
            if (stillPresent) {
                result.put("verified", false);
                result.put("reason", "重新执行检查规则 [" + issueType + "] 后，问题仍然存在: "
                        + tableName + (columnName != null && !columnName.isEmpty() ? "." + columnName : ""));
            } else {
                result.put("verified", true);
                result.put("reason", "重新执行检查规则 [" + issueType + "] 后，确认问题已解决");
            }
        } catch (Exception e) {
            log.error("验证问题修复时重新执行检查规则失败, id={}, issueType={}", id, issueType, e);
            result.put("verified", false);
            result.put("reason", "重新执行检查规则异常: " + e.getMessage());
        }
        return result;
    }

    /** 兼容大小写键名获取字符串字段 */
    private String getStrField(Map<String, Object> map, String upperKey, String lowerKey) {
        Object val = map.get(upperKey);
        if (val == null) val = map.get(lowerKey);
        return val != null ? val.toString() : null;
    }

    /** 标记问题为已修复 */
    @Override
    public void markAsFixed(Long id, Map<String, Object> body) {
        QualityIssue entity = new QualityIssue();
        entity.setId(id);
        // 【2026-09-12】改用规范状态 PENDING_VERIFY（待复检）。
        // 原实现硬编码 "FIXED" 且直接调 Dao（绕过 resolveIssue 的校验与规范化），
        // 会把历史别名写进库；QualityIssueStatus 自身文档已注明 FIXED「仅用于流转校验，不用于写库」。
        entity.setStatus(QualityIssueStatus.PENDING_VERIFY);
        String fromStatus = currentStatusOf(id);
        schemaMonitorDao.resolveIssue(entity);
        logStatusChange(id, fromStatus, QualityIssueStatus.PENDING_VERIFY);
    }

    /**
     * 标记问题为已修复（P3：DTO 重载）
     *
     * <p>当前实现仅依赖 id，DTO 中的 fixSummary/fixedBy 字段保留扩展用。
     * 内部委托给 {@link #markAsFixed(Long, Map)}，传 null 即可。</p>
     */
    @Override
    public void markAsFixed(Long id, QualityIssueMarkFixedRequest request) {
        // 当前 Service 实现仅依赖 id；request 中 fixSummary/fixedBy 供后续扩展使用
        markAsFixed(id, (Map<String, Object>) null);
    }

    /** 忽略问题 */
    @Override
    public void ignoreIssue(Long id) {
        QualityIssue entity = new QualityIssue();
        entity.setId(id);
        entity.setStatus("IGNORED");
        String fromStatus = currentStatusOf(id);
        schemaMonitorDao.resolveIssue(entity);
        logStatusChange(id, fromStatus, "IGNORED");
        log.info("已忽略问题 id={}", id);
    }

    // ==================== 流转日志（时间线数据源，2026-09-12 新增）====================

    /**
     * 查询问题当前状态（用于日志的 fromStatus）。
     *
     * @param id 问题 ID
     * @return 当前状态；查不到返回 null
     */
    private String currentStatusOf(Long id) {
        if (id == null) {
            return null;
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT STATUS AS \"status\" FROM DG_QUALITY_ISSUE WHERE ID = ?", id);
            return rows.isEmpty() ? null : str(rows.get(0).get("status"));
        } catch (Exception e) {
            log.warn("查询问题原状态失败: id={}, err={}", id, e.getMessage());
            return null;
        }
    }

    /**
     * 记录一次状态流转（写入 QUALITY_ISSUE_LOG，供「时间线」展示）。
     *
     * <p>状态未发生变化时不落日志，避免「保存但无变化」把时间线刷满。</p>
     *
     * @param issueId    问题 ID
     * @param fromStatus 原状态（可为 null）
     * @param toStatus   新状态
     */
    private void logStatusChange(Long issueId, String fromStatus, String toStatus) {
        if (issueId == null || toStatus == null) {
            return;
        }
        if (fromStatus != null && fromStatus.equals(toStatus)) {
            return;
        }
        writeIssueLog(issueId, actionTypeOf(toStatus), fromStatus, toStatus,
                "状态由 " + (fromStatus == null ? "未设置" : fromStatus) + " 变更为 " + toStatus);
    }

    /**
     * 状态 → 动作类型（前端 `timelineActionText` 需同步维护同名映射）。
     *
     * @param toStatus 目标状态
     * @return 动作类型
     */
    private String actionTypeOf(String toStatus) {
        if (QualityIssueStatus.PENDING_VERIFY.equals(toStatus)) {
            return "MARK_FIXED";
        }
        if ("IGNORED".equals(toStatus)) {
            return "IGNORE";
        }
        if ("OPEN".equals(toStatus)) {
            return "REOPEN";
        }
        return "STATUS_CHANGE";
    }

    /**
     * 写入一条问题流转日志。
     *
     * <p>日志失败只告警，不影响主流程（状态变更本身已生效）。</p>
     */
    private void writeIssueLog(Long issueId, String actionType, String fromStatus,
                               String toStatus, String remark) {
        try {
            QualityIssueLog row = new QualityIssueLog();
            row.setIssueId(issueId);
            row.setActionType(actionType);
            row.setFromStatus(fromStatus);
            row.setToStatus(toStatus);
            row.setOperator(currentOperator());
            row.setRemark(remark);
            qualityFixDao.insertLog(row);
        } catch (Exception e) {
            log.warn("写问题流转日志失败（不影响状态变更）: issueId={}, action={}, err={}",
                    issueId, actionType, e.getMessage());
        }
    }

    /**
     * 取当前操作人：优先 HTTP 头 {@code X-User-Id}（前端统一注入且 URL 编码），
     * 非 Web 线程（定时任务等）回退为 SYSTEM。
     */
    private String currentOperator() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null && attrs.getRequest() != null) {
                String v = attrs.getRequest().getHeader("X-User-Id");
                if (v != null && !v.trim().isEmpty()) {
                    return URLDecoder.decode(v.trim(), "UTF-8");
                }
            }
        } catch (Exception ignored) {
            // 非 Web 上下文，走默认值
        }
        return "SYSTEM";
    }

    /**
     * 获取质量统计报表
     *
     * <p>返回问题汇总 / 类型分布 / 严重程度分布 / 规则分布 / 最近检查 / 周趋势。</p>
     */
    @Override
    public Map<String, Object> getQualityStats() {
        Map<String, Object> stats = new LinkedHashMap<String, Object>();
        try {
            // ---------------- 1. 状态分布（B1：SQL 聚合，替代原「全表加载 + 内存遍历」）----------------
            Map<String, Integer> statusCounts = new LinkedHashMap<String, Integer>();
            int total = 0;
            for (Map<String, Object> row : jdbcTemplate.queryForList(
                    "SELECT STATUS AS \"status\", COUNT(*) AS \"cnt\" FROM DG_QUALITY_ISSUE GROUP BY STATUS")) {
                String st = str(row.get("status"));
                int cnt = intVal(row.get("cnt"));
                statusCounts.merge(st == null ? "OPEN" : st.toUpperCase(), cnt, Integer::sum);
                total += cnt;
            }

            // ---------------- 2. 按 9 态口径归类 ----------------
            int closedIssues = 0;
            int ignoredIssues = 0;
            for (Map.Entry<String, Integer> e : statusCounts.entrySet()) {
                if (isClosedStatus(e.getKey())) {
                    closedIssues += e.getValue();
                } else if (isIgnoredStatus(e.getKey())) {
                    ignoredIssues += e.getValue();
                }
            }
            int openIssues = Math.max(0, total - closedIssues - ignoredIssues);
            double closedRate = total > 0 ? Math.round(closedIssues * 10000.0 / total) / 100.0 : 0.0;
            double handledRate = total > 0
                    ? Math.round((closedIssues + ignoredIssues) * 10000.0 / total) / 100.0 : 0.0;

            Map<String, Object> summary = new LinkedHashMap<String, Object>();
            summary.put("total", total);
            summary.put("openIssues", openIssues);
            summary.put("closedIssues", closedIssues);
            summary.put("ignoredIssues", ignoredIssues);
            summary.put("closedRate", closedRate);
            summary.put("handledRate", handledRate);
            // 兼容旧字段：旧三态看板仍读 open/fixed/ignored。
            // 注意 fixed 对应 CLOSED —— 修复了"CLOSED 被旧逻辑归入待处理"的口径错误。
            summary.put("open", openIssues);
            summary.put("fixed", closedIssues);
            summary.put("ignored", ignoredIssues);
            stats.put("summary", summary);

            // ---------------- 3. 状态明细（含计数为 0 的状态，便于前端渲染完整状态条）----------------
            List<Map<String, Object>> byStatus = new ArrayList<Map<String, Object>>();
            for (String code : QualityIssueStatus.orderedStatuses()) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("status", code);
                m.put("statusText", QualityIssueStatus.label(code));
                Integer c = statusCounts.get(code);
                m.put("count", c == null ? 0 : c);
                byStatus.add(m);
            }
            stats.put("byStatus", byStatus);

            // ---------------- 4. 各类分布（聚合 SQL）----------------
            stats.put("byType", buildTypeDistribution(groupCount("ISSUE_TYPE")));
            stats.put("bySeverity", buildSeverityDistribution(groupCount("SEVERITY")));
            Map<String, Integer> ruleCounts = groupCount("RULE_NAME");
            ruleCounts.remove("(空)");
            stats.put("byRule", buildRuleDistribution(ruleCounts, total));

            List<Map<String, Object>> byFixMode = new ArrayList<Map<String, Object>>();
            for (Map.Entry<String, Integer> e : groupCount("FIX_MODE").entrySet()) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("fixMode", e.getKey());
                m.put("fixModeText", fixModeText(e.getKey()));
                m.put("count", e.getValue());
                byFixMode.add(m);
            }
            byFixMode.sort((a, b) -> intVal(b.get("count")) - intVal(a.get("count")));
            stats.put("byFixMode", byFixMode);

            // ---------------- 5. 质量分 + 问题族视角（B2 看板直接消费，避免前端二次聚合）----------------
            Map<String, Object> score = getQualityScore();
            Map<String, Object> scoreBrief = new LinkedHashMap<String, Object>();
            scoreBrief.put("score", score.get("score"));
            scoreBrief.put("level", score.get("level"));
            scoreBrief.put("levelText", score.get("levelText"));
            scoreBrief.put("familyCount", score.get("familyCount"));
            scoreBrief.put("closedFamilies", score.get("closedFamilies"));
            scoreBrief.put("totalDeduction", score.get("totalDeduction"));
            scoreBrief.put("algorithm", score.get("algorithm"));
            stats.put("score", scoreBrief);
            stats.put("families", score.get("families"));

            stats.put("lastCheck", buildLastCheckInfo());
            stats.put("trend", fetchWeeklyTrend());
        } catch (Exception e) {
            log.error("统计质量问题失败", e);
            throw new DataGovernanceException("统计质量问题失败：" + e.getMessage(), e);
        }
        return stats;
    }

    /** 已闭环状态（唯一终态）：真正整改完成 */
    private boolean isClosedStatus(String status) {
        return "CLOSED".equals(status);
    }

    /** 已忽略 / 接受风险 / 误报（终态：不计入「未闭环」，也不计入闭环率分子） */
    private boolean isIgnoredStatus(String status) {
        return "IGNORED".equals(status) || "FALSE_POSITIVE".equals(status) || "ACCEPTED_RISK".equals(status);
    }

    /**
     * 按指定列分组计数（B1：用聚合 SQL 替代全表加载）。
     *
     * @param column 列名（仅由本类内部以常量传入，无注入风险）
     * @return 值 → 计数
     */
    private Map<String, Integer> groupCount(String column) {
        Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
        String sql = "SELECT NVL(" + column + ", '(空)') AS \"k\", COUNT(*) AS \"cnt\" FROM DG_QUALITY_ISSUE "
                + "GROUP BY NVL(" + column + ", '(空)')";
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql)) {
            String k = str(row.get("k"));
            counts.merge(k == null ? "(空)" : k, intVal(row.get("cnt")), Integer::sum);
        }
        return counts;
    }

    /** 构建问题汇总统计 */
    private Map<String, Object> buildIssueSummary(int total, int open, int fixed, int ignored) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("open", open);
        summary.put("fixed", fixed);
        summary.put("ignored", ignored);
        summary.put("total", total);
        return summary;
    }

    /** 构建类型分布统计（按数量降序） */
    private List<Map<String, Object>> buildTypeDistribution(Map<String, Integer> typeCounts) {
        return typeCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("type", e.getKey());
                    m.put("text", getIssueTypeText(e.getKey()));
                    m.put("count", e.getValue());
                    return m;
                }).collect(Collectors.toList());
    }

    /** 构建严重程度分布统计（按数量降序） */
    private List<Map<String, Object>> buildSeverityDistribution(Map<String, Integer> severityCounts) {
        return severityCounts.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(java.util.Comparator.reverseOrder()))
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("severity", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                }).collect(Collectors.toList());
    }

    /**
     * 构建规则分布统计（Top 20，按数量降序）
     *
     * <p>与前端 QualityDashboardView.vue 的 byRule 表格列对齐，
     * 增加 issueCount 与 passRate 字段：
     * <ul>
     *   <li>issueCount = 该规则触发的问题数（与 count 同值，count 保留以向后兼容）</li>
     *   <li>passRate = 通过率，公式 100 - issueCount * 100.0 / totalChecks。
     *     由于当前数据源仅记录问题、不记录检查次数，totalChecks 不可得，
     *     这里以 totalIssues 作为分母近似计算；totalIssues 为 0 时取默认值 95.0。</li>
     * </ul>
     */
    private List<Map<String, Object>> buildRuleDistribution(Map<String, Integer> ruleCounts, int totalIssues) {
        final double DEFAULT_PASS_RATE = 95.0;
        return ruleCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(20)
                .map(e -> {
                    int issueCount = e.getValue();
                    double passRate;
                    if (totalIssues > 0) {
                        passRate = 100.0 - (issueCount * 100.0 / totalIssues);
                        if (passRate < 0.0) passRate = 0.0;
                    } else {
                        passRate = DEFAULT_PASS_RATE;
                    }
                    passRate = Math.round(passRate * 100.0) / 100.0;
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("ruleName", e.getKey());
                    m.put("count", issueCount);
                    m.put("issueCount", issueCount);
                    m.put("passRate", passRate);
                    return m;
                }).collect(Collectors.toList());
    }

    /** 构建最近检查信息 */
    private Map<String, Object> buildLastCheckInfo() {
        Map<String, Object> lastCheck = new LinkedHashMap<>();
        QualityCheckTask latest = qualityCheckTaskService.getLatestCompleted();
        if (latest != null) {
            lastCheck.put("taskId", latest.getId());
            lastCheck.put("taskName", latest.getTaskName());
            lastCheck.put("time", latest.getEndTime() != null ? latest.getEndTime() : latest.getCreateTime());
            lastCheck.put("issuesFound", latest.getIssuesFound());
            lastCheck.put("status", latest.getStatus());
            lastCheck.put("operator", latest.getOperator());
        } else {
            lastCheck.put("time", null);
            lastCheck.put("issuesFound", 0);
            lastCheck.put("status", "NONE");
        }
        return lastCheck;
    }

    /**
     * 查询最近 8 周每周新增问题数量
     *
     * <p>周标签由 Oracle 方言 'YYYY-MM-DD'（如 "2024-01-01"）表示该周周一日期。
     * TRUNC(..., 'IW') 仍为 Oracle 方言，已有 try-catch 容错以兼容 H2 等其它数据库。</p>
     */
    private List<Map<String, Object>> fetchWeeklyTrend() {
        String sql = "SELECT TO_CHAR(TRUNC(FOUND_TIME, 'IW'), 'YYYY-MM-DD') AS \"week\", " +
                     "COUNT(*) AS \"newIssues\" " +
                     "FROM DG_QUALITY_ISSUE " +
                     "WHERE FOUND_TIME >= TRUNC(SYSDATE) - 56 " +
                     "GROUP BY TRUNC(FOUND_TIME, 'IW') " +
                     "ORDER BY TRUNC(FOUND_TIME, 'IW') DESC";
        List<Map<String, Object>> result = new ArrayList<>();
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            for (Map<String, Object> row : rows) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("week", String.valueOf(row.get("week")));
                Object val = row.get("newIssues");
                m.put("newIssues", val instanceof Number ? ((Number) val).intValue() : 0);
                result.add(m);
            }
        } catch (Exception e) {
            log.warn("周趋势查询失败 (H2 可能不支持 TRUNC/TO_CHAR 组合): {}", e.getMessage());
        }
        return result;
    }

    /**
     * 问题类型 → 中文展示名称。
     *
     * <p>字典已抽取到 {@link QualityIssueTypeDict}，与仪表盘问题分布饼图共用同一份，
     * 避免两处各自维护导致新增类型漏映射（历史缺陷）。</p>
     */
    private String getIssueTypeText(String type) {
        return QualityIssueTypeDict.text(type);
    }

    // ==================== P0-8 问题族聚合 ====================

    /**
     * 查询问题族列表。
     *
     * <p>按 ROOT_CAUSE_KEY 聚合 DG_QUALITY_ISSUE，返回族规模、涉及表数、整改模式、
     * 严重度分布与样例描述。使用 JdbcTemplate 执行原生 SQL 的原因：
     * 需要 Oracle 的 COUNT(DISTINCT)/SUM(CASE) 与中文别名，与本类既有
     * getQualityStats 的实现方式保持一致。</p>
     *
     * @return 问题族列表
     */
    @Override
    public List<Map<String, Object>> listIssueFamilies() {
        String sql =
                "SELECT ISSUE_GROUP_ID AS \"groupId\", ROOT_CAUSE_KEY AS \"rootCauseKey\", " +
                "       ISSUE_TYPE AS \"issueType\", MAX(TABLE_OWNER) AS \"tableOwner\", " +
                "       COUNT(*) AS \"affectedCount\", COUNT(DISTINCT TABLE_NAME) AS \"tableCount\", " +
                "       MAX(FIX_MODE) AS \"fixMode\", " +
                "       SUM(CASE WHEN SEVERITY = 'HIGH' THEN 1 ELSE 0 END) AS \"highCount\", " +
                "       SUM(CASE WHEN SEVERITY = 'MEDIUM' THEN 1 ELSE 0 END) AS \"mediumCount\", " +
                "       SUM(CASE WHEN SEVERITY = 'LOW' THEN 1 ELSE 0 END) AS \"lowCount\", " +
                "       SUM(CASE WHEN STATUS = 'OPEN' THEN 1 ELSE 0 END) AS \"openCount\", " +
                "       MIN(DESCRIPTION) AS \"sampleDescription\" " +
                "FROM DG_QUALITY_ISSUE " +
                "WHERE ROOT_CAUSE_KEY IS NOT NULL " +
                "GROUP BY ISSUE_GROUP_ID, ROOT_CAUSE_KEY, ISSUE_TYPE " +
                "ORDER BY COUNT(*) DESC, ISSUE_GROUP_ID";
        List<Map<String, Object>> families = new ArrayList<Map<String, Object>>();
        try {
            for (Map<String, Object> row : jdbcTemplate.queryForList(sql)) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                String issueType = str(row.get("issueType"));
                String fixMode = str(row.get("fixMode"));
                m.put("groupId", row.get("groupId"));
                m.put("rootCauseKey", row.get("rootCauseKey"));
                m.put("issueType", issueType);
                m.put("issueTypeText", getIssueTypeText(issueType));
                m.put("tableOwner", row.get("tableOwner"));
                m.put("affectedCount", intVal(row.get("affectedCount")));
                m.put("tableCount", intVal(row.get("tableCount")));
                m.put("fixMode", fixMode);
                m.put("fixModeText", fixModeText(fixMode));
                m.put("highCount", intVal(row.get("highCount")));
                m.put("mediumCount", intVal(row.get("mediumCount")));
                m.put("lowCount", intVal(row.get("lowCount")));
                m.put("openCount", intVal(row.get("openCount")));
                m.put("sampleDescription", row.get("sampleDescription"));
                families.add(m);
            }
        } catch (Exception e) {
            log.error("查询问题族列表失败", e);
            throw new DataGovernanceException("查询问题族列表失败：" + e.getMessage(), e);
        }
        return families;
    }

    /**
     * 重算问题族归属。
     *
     * <p>三步：补全族键 → 统计族规模 → 逐族刷新编号/规模/整改模式。
     * 建议每次质量检查执行完成后调用，使新发现的问题自动归族
     * （批量插入时已内联 ROOT_CAUSE_KEY/FIX_MODE，此处负责编号与规模）。</p>
     *
     * @return 刷新结果：familyCount / keyFilled / updated / families
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> refreshIssueFamilies() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        try {
            // 1) 补全缺失的问题族键（历史数据或异常写入的兜底）
            int keyFilled = jdbcTemplate.update(
                    "UPDATE DG_QUALITY_ISSUE " +
                    "SET ROOT_CAUSE_KEY = ISSUE_TYPE || '@' || NVL(TABLE_OWNER, '(未知)') " +
                    "WHERE ROOT_CAUSE_KEY IS NULL OR ROOT_CAUSE_KEY = ''");

            // 2) 统计各族规模（排序与首次聚合脚本一致，保证问题族编号稳定）
            List<Map<String, Object>> groups = jdbcTemplate.queryForList(
                    "SELECT ROOT_CAUSE_KEY AS \"rootCauseKey\", ISSUE_TYPE AS \"issueType\", COUNT(*) AS \"cnt\" " +
                    "FROM DG_QUALITY_ISSUE " +
                    "WHERE ROOT_CAUSE_KEY IS NOT NULL " +
                    "GROUP BY ROOT_CAUSE_KEY, ISSUE_TYPE " +
                    "ORDER BY ISSUE_TYPE, ROOT_CAUSE_KEY");

            // 3) 逐族刷新编号 / 规模 / 整改模式
            int seq = 0;
            int updated = 0;
            List<Map<String, Object>> families = new ArrayList<Map<String, Object>>();
            for (Map<String, Object> g : groups) {
                seq++;
                String key = str(g.get("rootCauseKey"));
                String issueType = str(g.get("issueType"));
                int cnt = intVal(g.get("cnt"));
                String groupId = String.format("QG%04d", seq);
                String fixMode = resolveFixMode(issueType);
                updated += jdbcTemplate.update(
                        "UPDATE DG_QUALITY_ISSUE SET ISSUE_GROUP_ID = ?, AFFECTED_COUNT = ?, FIX_MODE = ? " +
                        "WHERE ROOT_CAUSE_KEY = ?",
                        groupId, cnt, fixMode, key);

                Map<String, Object> f = new LinkedHashMap<String, Object>();
                f.put("groupId", groupId);
                f.put("rootCauseKey", key);
                f.put("affectedCount", cnt);
                f.put("fixMode", fixMode);
                families.add(f);
            }
            result.put("familyCount", families.size());
            result.put("keyFilled", keyFilled);
            result.put("updated", updated);
            result.put("families", families);
            log.info("问题族刷新完成：族数={}, 补全族键={}, 更新行数={}", families.size(), keyFilled, updated);
        } catch (Exception e) {
            log.error("问题族刷新失败", e);
            throw new DataGovernanceException("问题族刷新失败：" + e.getMessage(), e);
        }
        return result;
    }

    // ==================== 质量分（拍板定案：按问题族加权扣分）====================

    /** 族扣分权重：严重级 → 权重（取族内最高级） */
    private static final int SCORE_WEIGHT_HIGH = 3;
    private static final int SCORE_WEIGHT_MEDIUM = 2;
    private static final int SCORE_WEIGHT_LOW = 1;

    /**
     * 计算数据质量分（族加权扣分）。
     *
     * <p>算法：{@code 质量分 = MAX(0, 100 - Σ_族[权重 × (1 + log10(受影响对象数))])}。设计取舍：</p>
     * <ul>
     *   <li>按<b>族</b>而非按条扣分——同一根因修一次即解决整族；若按条线性扣分，
     *       1937 条同类问题会把分数直接打到 0，失去区分度</li>
     *   <li>权重取族内最高严重级：HIGH=3 / MEDIUM=2 / LOW=1</li>
     *   <li>规模取对数：1 条与 1000 条体现"是否成规模"，避免规模主导分数</li>
     *   <li><b>已闭环的族不扣分</b>，整改有效则分数回升（正向激励）</li>
     * </ul>
     */
    @Override
    public Map<String, Object> getQualityScore() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        try {
            String sql =
                    "SELECT NVL(ROOT_CAUSE_KEY, ISSUE_TYPE || '@' || NVL(TABLE_OWNER, '(未知)')) AS \"groupKey\", " +
                    "       ISSUE_TYPE AS \"issueType\", " +
                    "       COUNT(*) AS \"cnt\", " +
                    "       COUNT(DISTINCT TABLE_NAME) AS \"tableCount\", " +
                    "       SUM(CASE WHEN SEVERITY = 'HIGH' THEN 1 ELSE 0 END) AS \"highCount\", " +
                    "       SUM(CASE WHEN SEVERITY = 'MEDIUM' THEN 1 ELSE 0 END) AS \"mediumCount\", " +
                    "       SUM(CASE WHEN SEVERITY = 'LOW' THEN 1 ELSE 0 END) AS \"lowCount\", " +
                    "       SUM(CASE WHEN STATUS IN ('CLOSED','IGNORED','FALSE_POSITIVE','ACCEPTED_RISK') THEN 1 ELSE 0 END) AS \"closedCount\" " +
                    "FROM DG_QUALITY_ISSUE " +
                    "GROUP BY NVL(ROOT_CAUSE_KEY, ISSUE_TYPE || '@' || NVL(TABLE_OWNER, '(未知)')), ISSUE_TYPE " +
                    "ORDER BY COUNT(*) DESC";

            List<Map<String, Object>> families = new ArrayList<Map<String, Object>>();
            int totalIssues = 0;
            int openIssues = 0;
            int closedFamilies = 0;
            double totalDeduction = 0.0;

            for (Map<String, Object> row : jdbcTemplate.queryForList(sql)) {
                String groupKey = str(row.get("groupKey"));
                String issueType = str(row.get("issueType"));
                int cnt = intVal(row.get("cnt"));
                int closedCount = intVal(row.get("closedCount"));
                int high = intVal(row.get("highCount"));
                int medium = intVal(row.get("mediumCount"));

                totalIssues += cnt;
                openIssues += (cnt - closedCount);

                boolean fullyClosed = cnt > 0 && closedCount >= cnt;
                int weight = high > 0 ? SCORE_WEIGHT_HIGH
                        : (medium > 0 ? SCORE_WEIGHT_MEDIUM : SCORE_WEIGHT_LOW);
                double deduction = fullyClosed ? 0.0 : weight * (1.0 + Math.log10(cnt + 1.0));
                deduction = Math.round(deduction * 100.0) / 100.0;
                if (fullyClosed) {
                    closedFamilies++;
                }
                totalDeduction += deduction;

                Map<String, Object> f = new LinkedHashMap<String, Object>();
                f.put("groupKey", groupKey);
                f.put("issueType", issueType);
                f.put("issueTypeText", getIssueTypeText(issueType));
                f.put("affectedCount", cnt);
                f.put("tableCount", intVal(row.get("tableCount")));
                f.put("severity", high > 0 ? "HIGH" : (medium > 0 ? "MEDIUM" : "LOW"));
                f.put("weight", weight);
                f.put("deduction", deduction);
                f.put("closed", fullyClosed);
                f.put("closedCount", closedCount);
                families.add(f);
            }

            totalDeduction = Math.round(totalDeduction * 100.0) / 100.0;
            double score = Math.round(Math.max(0.0, 100.0 - totalDeduction) * 10.0) / 10.0;

            result.put("score", score);
            result.put("level", scoreLevel(score));
            result.put("levelText", scoreLevelText(score));
            result.put("familyCount", families.size());
            result.put("closedFamilies", closedFamilies);
            result.put("totalIssues", totalIssues);
            result.put("openIssues", openIssues);
            result.put("totalDeduction", totalDeduction);
            result.put("families", families);
            result.put("algorithm",
                    "质量分 = MAX(0, 100 - Σ_族[权重×(1+log10(受影响对象数))])；权重 HIGH=3/MEDIUM=2/LOW=1；已闭环族不扣分");
            log.info("质量分计算完成：score={}, 族数={}(已闭环 {}), 总扣分={}",
                    score, families.size(), closedFamilies, totalDeduction);
        } catch (Exception e) {
            log.error("计算质量分失败", e);
            throw new DataGovernanceException("计算质量分失败：" + e.getMessage(), e);
        }
        return result;
    }

    /** 质量分等级编码 */
    private String scoreLevel(double score) {
        if (score >= 90) {
            return "EXCELLENT";
        }
        if (score >= 75) {
            return "GOOD";
        }
        if (score >= 60) {
            return "FAIR";
        }
        return "POOR";
    }

    /** 质量分等级中文名 */
    private String scoreLevelText(double score) {
        if (score >= 90) {
            return "优";
        }
        if (score >= 75) {
            return "良";
        }
        if (score >= 60) {
            return "中";
        }
        return "差";
    }

    // ==================== 运营指标（B3：维度覆盖 / 自动化占比 / 任务成功率）====================

    /** 质量维度顺序（六维 + 量级扩展）；未覆盖的维度也会返回，用于暴露空白 */
    private static final String[] DIMENSION_ORDER = {
            "COMPLETENESS", "VALIDITY", "CONSISTENCY", "UNIQUENESS", "ACCURACY", "TIMELINESS", "VOLUME"
    };

    /**
     * 规则类型 → 质量维度 的派生映射（维度口径的唯一来源）。
     *
     * <p><b>为什么是派生而不是表上的字段</b>：{@code QUALITY_CHECK_RULE} 表<b>没有</b> DIMENSION 列，
     * 实体 {@link QualityIssueServiceImpl} 侧的 {@code QualityRule} 与契约
     * （{@code scripts/contracts.js}）也都没有该字段 —— 维度本来就只由规则类型决定（函数依赖），
     * 再单开一列需要人工维护，必然与引擎能力漂移。因此这里按<b>引擎实际支持的规则类型</b>推导：
     * 键与 {@code QualityCheckService.dispatchRuleCheck} 的分支一一对应，
     * 引擎一旦新增类型，只需在此补一行，不存在"规则标了维度但引擎不认"或反过来的错配。</p>
     *
     * <p>未列出的类型不归入任何维度，只计入 {@code unmappedRuleTypes} 显式返回
     * （避免本项目反复踩过的"静默跳过"）。当前未映射的是 {@code MISSING_INDEX}
     * —— 索引缺失属结构规范问题，不对应数据质量六维。</p>
     */
    private static final Map<String, String> RULE_TYPE_DIMENSION = new HashMap<String, String>();

    static {
        // 完整性：值或元数据是否缺失
        RULE_TYPE_DIMENSION.put("NULL_RATE", "COMPLETENESS");
        RULE_TYPE_DIMENSION.put("MISSING_COMMENT", "COMPLETENESS");
        // 有效性：是否符合格式 / 命名 / 类型规范
        RULE_TYPE_DIMENSION.put("FORMAT", "VALIDITY");
        RULE_TYPE_DIMENSION.put("NAMING_CONVENTION", "VALIDITY");
        RULE_TYPE_DIMENSION.put("TYPE_MISMATCH", "VALIDITY");
        // 准确性：取值是否落在合法域 / 满足业务规则
        RULE_TYPE_DIMENSION.put("VALUE_RANGE", "ACCURACY");
        RULE_TYPE_DIMENSION.put("CUSTOM_SQL", "ACCURACY");
        // 一致性：跨表引用与关系是否成立
        RULE_TYPE_DIMENSION.put("MISSING_FOREIGN_KEY", "CONSISTENCY");
        RULE_TYPE_DIMENSION.put("ORPHAN_TABLE", "CONSISTENCY");
        // 注：RELATION_CONFIG_MISSING 由监控条目声明，但引擎目前没有该分支（无对应检查规则行），
        //     映射在此仅为口径完备，不会产生任何计数。
        RULE_TYPE_DIMENSION.put("RELATION_CONFIG_MISSING", "CONSISTENCY");
        // 唯一性：主键缺失 / 取值重复
        RULE_TYPE_DIMENSION.put("MISSING_PRIMARY_KEY", "UNIQUENESS");
        RULE_TYPE_DIMENSION.put("DUPLICATE_RATE", "UNIQUENESS");
        // 量级：行数量级异常
        RULE_TYPE_DIMENSION.put("ROW_COUNT", "VOLUME");
        RULE_TYPE_DIMENSION.put("VOLUME_ANOMALY", "VOLUME");
    }

    /** 规则类型 → 质量维度；未映射返回 null（由调用方计入 unmappedRuleTypes） */
    private String ruleTypeToDimension(String ruleType) {
        return ruleType == null ? null : RULE_TYPE_DIMENSION.get(ruleType.trim().toUpperCase());
    }

    /** Map 计数累加（同一维度可能由多个规则类型归集而来） */
    private void accumulate(Map<String, Integer> target, String key, int delta) {
        Integer prev = target.get(key);
        target.put(key, prev == null ? delta : prev + delta);
    }

    /** 质量维度中文名 */
    private String dimensionText(String dimension) {
        if (dimension == null) {
            return "";
        }
        switch (dimension.toUpperCase()) {
            case "COMPLETENESS": return "完整性";
            case "VALIDITY":     return "有效性";
            case "CONSISTENCY":  return "一致性";
            case "UNIQUENESS":   return "唯一性";
            case "ACCURACY":     return "准确性";
            case "TIMELINESS":   return "时效性";
            case "VOLUME":       return "量级";
            default:             return dimension;
        }
    }

    @Override
    public Map<String, Object> getOperationMetrics() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        try {
            // ---------------- 1. 维度覆盖 ----------------
            // 维度由 RULE_TYPE 派生（见 RULE_TYPE_DIMENSION）：表上没有维度列，故按 RULE_TYPE 分组后
            // 在内存归集。启用判定与引擎保持同一口径（true / 1 均视为启用）。
            Map<String, Integer> ruleCountByDim = new LinkedHashMap<String, Integer>();
            Map<String, Integer> enabledRuleByDim = new LinkedHashMap<String, Integer>();
            Map<String, Integer> unmappedRuleTypes = new LinkedHashMap<String, Integer>();
            for (Map<String, Object> row : jdbcTemplate.queryForList(
                    "SELECT RULE_TYPE AS \"type\", COUNT(*) AS \"cnt\", "
                            + "SUM(CASE WHEN UPPER(TO_CHAR(ENABLED)) IN ('1', 'TRUE') THEN 1 ELSE 0 END) AS \"onCnt\" "
                            + "FROM DG_QUALITY_CHECK_RULE GROUP BY RULE_TYPE")) {
                String type = str(row.get("type"));
                String dim = ruleTypeToDimension(type);
                if (dim == null) {
                    accumulate(unmappedRuleTypes, type == null ? "(空)" : type, intVal(row.get("cnt")));
                    continue;
                }
                accumulate(ruleCountByDim, dim, intVal(row.get("cnt")));
                accumulate(enabledRuleByDim, dim, intVal(row.get("onCnt")));
            }
            // 问题数按维度归集：DG_QUALITY_ISSUE.ISSUE_TYPE 与规则类型同域，用同一张映射归集
            Map<String, Integer> issueCountByDim = new LinkedHashMap<String, Integer>();
            for (Map<String, Object> row : jdbcTemplate.queryForList(
                    "SELECT ISSUE_TYPE AS \"type\", COUNT(*) AS \"cnt\" FROM DG_QUALITY_ISSUE GROUP BY ISSUE_TYPE")) {
                String dim = ruleTypeToDimension(str(row.get("type")));
                if (dim == null) {
                    continue;
                }
                accumulate(issueCountByDim, dim, intVal(row.get("cnt")));
            }

            List<Map<String, Object>> dimensions = new ArrayList<Map<String, Object>>();
            int coveredCount = 0;
            for (String dim : DIMENSION_ORDER) {
                int enabledRules = enabledRuleByDim.containsKey(dim) ? enabledRuleByDim.get(dim) : 0;
                boolean covered = enabledRules > 0;
                if (covered) {
                    coveredCount++;
                }
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("dimension", dim);
                m.put("dimensionText", dimensionText(dim));
                m.put("ruleCount", ruleCountByDim.containsKey(dim) ? ruleCountByDim.get(dim) : 0);
                m.put("enabledRuleCount", enabledRules);
                m.put("issueCount", issueCountByDim.containsKey(dim) ? issueCountByDim.get(dim) : 0);
                m.put("covered", covered);
                dimensions.add(m);
            }
            result.put("dimensions", dimensions);
            result.put("coveredDimensionCount", coveredCount);
            result.put("totalDimensionCount", DIMENSION_ORDER.length);
            // 未映射到任何质量维度的规则类型（当前为 MISSING_INDEX）——显式暴露，不静默丢弃
            result.put("unmappedRuleTypes", unmappedRuleTypes);

            // ---------------- 2. 整改自动化占比（L0 自动整改 / L1 脚本待审）----------------
            Map<String, Integer> fixModeCounts = new LinkedHashMap<String, Integer>();
            int issueTotal = 0;
            for (Map<String, Object> row : jdbcTemplate.queryForList(
                    "SELECT NVL(FIX_MODE, 'L2') AS \"mode\", COUNT(*) AS \"cnt\" FROM DG_QUALITY_ISSUE GROUP BY NVL(FIX_MODE, 'L2')")) {
                String mode = str(row.get("mode"));
                int cnt = intVal(row.get("cnt"));
                fixModeCounts.put(mode, cnt);
                issueTotal += cnt;
            }
            int autoCount = 0;
            int scriptCount = 0;
            for (Map.Entry<String, Integer> e : fixModeCounts.entrySet()) {
                if ("L0".equalsIgnoreCase(e.getKey())) {
                    autoCount += e.getValue();
                } else if ("L1".equalsIgnoreCase(e.getKey())) {
                    scriptCount += e.getValue();
                }
            }
            Map<String, Object> automation = new LinkedHashMap<String, Object>();
            automation.put("l0Count", autoCount);
            automation.put("l1Count", scriptCount);
            automation.put("automationCount", autoCount + scriptCount);
            automation.put("totalIssues", issueTotal);
            automation.put("automationRatio", issueTotal > 0
                    ? Math.round((autoCount + scriptCount) * 10000.0 / issueTotal) / 100.0 : 0.0);
            automation.put("byFixMode", fixModeCounts);
            result.put("automation", automation);

            // ---------------- 3. 检查任务成功率 ----------------
            Map<String, Integer> taskStatusCounts = new LinkedHashMap<String, Integer>();
            int taskTotal = 0;
            for (Map<String, Object> row : jdbcTemplate.queryForList(
                    "SELECT NVL(STATUS, 'UNKNOWN') AS \"st\", COUNT(*) AS \"cnt\" FROM DG_QUALITY_CHECK_TASK GROUP BY NVL(STATUS, 'UNKNOWN')")) {
                String st = str(row.get("st"));
                int cnt = intVal(row.get("cnt"));
                taskStatusCounts.put(st, cnt);
                taskTotal += cnt;
            }
            int completed = taskStatusCounts.containsKey("COMPLETED") ? taskStatusCounts.get("COMPLETED") : 0;
            Map<String, Object> taskSuccess = new LinkedHashMap<String, Object>();
            taskSuccess.put("total", taskTotal);
            taskSuccess.put("completed", completed);
            taskSuccess.put("failed", taskStatusCounts.containsKey("FAILED") ? taskStatusCounts.get("FAILED") : 0);
            taskSuccess.put("running", taskStatusCounts.containsKey("RUNNING") ? taskStatusCounts.get("RUNNING") : 0);
            taskSuccess.put("successRate", taskTotal > 0
                    ? Math.round(completed * 10000.0 / taskTotal) / 100.0 : 0.0);
            taskSuccess.put("byStatus", taskStatusCounts);
            result.put("taskSuccess", taskSuccess);
        } catch (Exception e) {
            log.error("统计运营指标失败", e);
            throw new DataGovernanceException("统计运营指标失败：" + e.getMessage(), e);
        }
        return result;
    }

    /**
     * 获取状态机定义。
     *
     * @return statuses（有序状态列表，含 code/label/nextStates）与 transitions（流转表）
     */
    @Override
    public Map<String, Object> getStatusMachine() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> statuses = new ArrayList<Map<String, Object>>();
        for (String code : QualityIssueStatus.orderedStatuses()) {
            Map<String, Object> s = new LinkedHashMap<String, Object>();
            s.put("code", code);
            s.put("label", QualityIssueStatus.label(code));
            s.put("nextStates", new ArrayList<String>(QualityIssueStatus.nextStates(code)));
            statuses.add(s);
        }
        result.put("statuses", statuses);
        result.put("supportedStatuses", new ArrayList<String>(QualityIssueStatus.supportedStatuses()));
        return result;
    }

    /**
     * 依据问题类型判定整改模式（与方案"四级整改"一致）。
     *
     * @param issueType 问题类型
     * @return L0 / L1 / L2 / L3，未知类型默认 L2（需人工判断）
     */
    private String resolveFixMode(String issueType) {
        if (issueType == null) {
            return "L2";
        }
        switch (issueType.toUpperCase()) {
            // L0 类（需人工处置）：如缺少注释 —— 平台不再自动整改，需人工处理
            case "MISSING_COMMENT":
                return "L0";
            // L1 脚本待审：涉及 DDL 结构变更，生成脚本由 DBA 审批
            case "MISSING_FOREIGN_KEY":
            case "MISSING_PRIMARY_KEY":
            case "MISSING_INDEX":
            case "NAMING_CONVENTION":
            case "TYPE_MISMATCH":
                return "L1";
            // L3 仅告警：趋势类，不强制整改
            case "VOLUME_ANOMALY":
            case "DISTRIBUTION_DRIFT":
                return "L3";
            // L2 工单派发：需业务语义判断
            case "FORMAT":
            case "NULL_RATE":
            case "DUPLICATE_RATE":
            case "VALUE_RANGE":
            case "ROW_COUNT":
                return "L2";
            default:
                return "L2";
        }
    }

    /**
     * 整改模式中文名。
     *
     * @param fixMode 模式编码
     * @return 中文名
     */
    private String fixModeText(String fixMode) {
        if (fixMode == null) {
            return "";
        }
        switch (fixMode.toUpperCase()) {
            // 2026-09-12：L0 自动整改已关闭 —— 该模式改由人工处置，文案同步调整
            // （保留 "L0" 编码不变，仅改中文名，避免影响既有数据与筛选）
            case "L0": return "需人工处置";
            case "L1": return "脚本待审";
            case "L2": return "工单派发";
            case "L3": return "仅告警";
            default:   return fixMode;
        }
    }

    /** Object → String 安全转换 */
    private String str(Object o) {
        return o == null ? null : o.toString();
    }

    /** Object → int 安全转换（Oracle NUMBER 可能返回 BigDecimal） */
    private int intVal(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }

    /** Object → long 安全转换（Oracle NUMBER 可能返回 BigDecimal） */
    private Long longVal(Object o) {
        return o instanceof Number ? Long.valueOf(((Number) o).longValue()) : null;
    }
}
