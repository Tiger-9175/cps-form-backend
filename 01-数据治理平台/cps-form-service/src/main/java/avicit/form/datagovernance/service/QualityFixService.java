package avicit.form.datagovernance.service;
import com.baomidou.dynamic.datasource.annotation.DS;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.dao.QualityFixDao;
import avicit.form.datagovernance.entity.QualityFixOrder;
import avicit.form.datagovernance.entity.QualityFixScript;
import avicit.form.datagovernance.entity.QualityIssueLog;
import avicit.form.datagovernance.entity.QualityOwnerDeptMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 整改闭环服务（P2）
 *
 * <p>落实方案「四级整改」与「三条铁律」：</p>
 * <table border="1">
 *   <tr><th>级别</th><th>适用</th><th>本服务动作</th></tr>
 *   <tr><td>L0 自动整改</td><td>仅改治理平台自身元数据</td><td>{@link #autoTriage}</td></tr>
 *   <tr><td>L1 脚本待审</td><td>涉及 DDL 结构变更</td><td>{@link #generateScripts} / {@link #approveScript} / {@link #executeScript}</td></tr>
 *   <tr><td>L2 工单派发</td><td>需业务语义判断</td><td>{@link #createOrders} / {@link #feedbackOrder} / {@link #recheckOrder}</td></tr>
 *   <tr><td>L3 仅告警</td><td>趋势类</td><td>不做动作，由告警中心提示</td></tr>
 * </table>
 *
 * <p><b>三条铁律在本服务中的体现</b>：</p>
 * <ol>
 *   <li>L0 <b>绝不改写业务库的业务数据</b>——只更新 DG_QUALITY_ISSUE 自身的
 *       状态/责任人/模式字段，可回滚；</li>
 *   <li>L1 <b>脚本必须人工审批</b>，且自动执行仅限白名单
 *       （{@code CREATE INDEX}）且脚本中不得含占位符；</li>
 *   <li>L2 <b>需业务判断的一律派工单</b>，系统只判定异常、不替业务决策。</li>
 * </ol>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@Service
@DS("lcqd")
public class QualityFixService {

    private static final Logger log = LoggerFactory.getLogger(QualityFixService.class);

    /** 可自动执行的脚本白名单正则（严格匹配，防止注入与误执行） */
    private static final Pattern EXECUTABLE_DDL = Pattern.compile(
            "^CREATE\\s+INDEX\\s+[A-Za-z0-9_]+\\s+ON\\s+[A-Za-z0-9_.]+\\s*\\(\\s*[A-Za-z0-9_]+\\s*\\)\\s*;?$",
            Pattern.CASE_INSENSITIVE);

    /** 脚本占位符标记：含此标记的脚本必须人工补全，禁止自动执行 */
    private static final String PLACEHOLDER_MARK = "<";

    /** 改造脚本 DAO */
    @Autowired
    private QualityFixDao qualityFixDao;

    /** 用于执行白名单 DDL（L1 审批通过后） */
    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 检查引擎，提供复检能力 {@code isIssueStillPresent} */
    @Autowired
    private QualityCheckService qualityCheckService;

    // ==================== 一、责任人解析（派单兜底） ====================

    /**
     * 查询库责任映射清单。
     *
     * @param enabledOnly 是否只取启用项
     * @return 映射列表
     */
    public List<QualityOwnerDeptMap> listOwnerDeptMaps(boolean enabledOnly) {
        return qualityFixDao.findOwnerDeptMaps(enabledOnly);
    }

    /**
     * 更新库责任映射（部门/责任人/联系方式）。
     *
     * @param map      映射实体（需含 id）
     * @param operator 操作人（用于日志留痕）
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int saveOwnerDeptMap(QualityOwnerDeptMap map, String operator) {
        if (map == null || map.getId() == null) {
            throw new DataGovernanceException("映射 ID 不能为空");
        }
        int n = qualityFixDao.updateOwnerDeptMap(map);
        if (n == 0) {
            throw new DataGovernanceException("库责任映射不存在：id=" + map.getId());
        }
        log.info("库责任映射已更新：id={}, dept={}, assignee={}, operator={}",
                map.getId(), map.getDeptName(), map.getAssignee(), operator);
        return n;
    }

    /**
     * 三层兜底解析责任人。
     *
     * @param ownerName 库名
     * @param tableName 表名
     * @return {@code {deptName, assignee, source}}；解析不到时 source=UNASSIGNED
     */
    private Map<String, Object> resolveAssignee(String ownerName, String tableName) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        try {
            List<Map<String, Object>> rows = qualityFixDao.resolveAssignee(ownerName, tableName);
            if (rows != null && !rows.isEmpty()) {
                Map<String, Object> row = rows.get(0);
                String dept = str(row.get("deptName"));
                String assignee = str(row.get("assignee"));
                // 部门为"待指定"等占位值时不视为有效解析
                boolean usable = (assignee != null && !assignee.isEmpty())
                        || (dept != null && !dept.isEmpty() && !"待指定".equals(dept));
                if (usable) {
                    result.put("deptName", dept == null ? "" : dept);
                    result.put("assignee", assignee == null ? "" : assignee);
                    result.put("source", str(row.get("source")));
                    return result;
                }
            }
        } catch (Exception e) {
            log.warn("解析责任人失败：owner={}, table={}, err={}", ownerName, tableName, e.getMessage());
        }
        result.put("deptName", "");
        result.put("assignee", "");
        result.put("source", "UNASSIGNED");
        return result;
    }

    // ============ 二、L0 自动整改（已关闭，2026-09-12；接口保留但前端不再调用） ============

    /**
     * L0 自动整改：对 OPEN 问题族自动定级。
     *
     * <p><b>只改治理平台自身字段</b>（责任人 / 责任部门 / 状态），不触碰业务库，
     * 全部动作写入 QUALITY_ISSUE_LOG，可追溯。</p>
     *
     * <p>为什么这是安全的 L0：整改对象是治理平台的元数据（问题记录本身），
     * 改错了只影响治理平台、不碰生产数据、且可通过日志回滚。</p>
     *
     * @param operator 操作人
     * @return 结果：familyCount / triaged / assigned / unassigned / details
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> autoTriage(String operator) {
        List<Map<String, Object>> targets = qualityFixDao.findTriageTargets();
        int triaged = 0;
        int assigned = 0;
        int unassigned = 0;
        List<Map<String, Object>> details = new ArrayList<Map<String, Object>>();

        for (Map<String, Object> t : targets) {
            String groupId = str(t.get("issueGroupId"));
            String rootCauseKey = str(t.get("rootCauseKey"));
            String owner = str(t.get("tableOwner"));
            String issueType = str(t.get("issueType"));
            int cnt = intVal(t.get("cnt"));

            // 1) 解析责任人并回填
            Map<String, Object> who = resolveAssignee(owner, null);
            String dept = str(who.get("deptName"));
            String assignee = str(who.get("assignee"));
            String source = str(who.get("source"));
            if ("UNASSIGNED".equals(source)) {
                unassigned++;
            } else {
                assigned++;
                qualityFixDao.updateGroupAssignee(groupId, dept, assignee);
            }

            // 2) 状态推进 OPEN → TRIAGED（只推进仍为 OPEN 的问题）
            int n = qualityFixDao.updateGroupStatusIfOpen(groupId, "TRIAGED");
            triaged += n;

            // 3) 写流转日志
            QualityIssueLog logRow = new QualityIssueLog();
            logRow.setIssueGroupId(groupId);
            logRow.setRootCauseKey(rootCauseKey);
            logRow.setActionType("AUTO_TRIAGE");
            logRow.setFromStatus("OPEN");
            logRow.setToStatus("TRIAGED");
            logRow.setOperator(operator);
            logRow.setRemark("L0 自动定级：问题类型=" + issueType + "，影响 " + cnt + " 个对象，"
                    + "责任人来源=" + source
                    + ("UNASSIGNED".equals(source) ? "（未解析到，需人工指派）" : "(" + dept + "/" + assignee + ")"));
            qualityFixDao.insertLog(logRow);

            Map<String, Object> d = new LinkedHashMap<String, Object>();
            d.put("groupId", groupId);
            d.put("issueType", issueType);
            d.put("affected", cnt);
            d.put("assignSource", source);
            d.put("deptName", dept);
            d.put("assignee", assignee);
            d.put("triaged", n);
            details.add(d);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("familyCount", targets.size());
        result.put("triaged", triaged);
        result.put("assigned", assigned);
        result.put("unassigned", unassigned);
        result.put("details", details);
        log.info("L0 自动定级完成：族数={}, 推进问题={}, 已派={}, 未解析={}",
                targets.size(), triaged, assigned, unassigned);
        return result;
    }

    // ==================== 三、L1 脚本生成与审批 ====================

    /**
     * 按问题生成整改脚本（L1）。
     *
     * <p><b>可完全生成</b>的只有 {@code MISSING_INDEX}（建索引）；
     * 其余类型因缺少必要信息（如外键的父表、主键的组成字段），
     * 生成的是<b>含占位符的草稿</b>，必须人工补全后才能提交审批——
     * 占位符脚本禁止自动执行。</p>
     *
     * @param issueIds 问题 ID 列表
     * @param operator 操作人
     * @return 结果：requested / generated / executable / needManual
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> generateScripts(List<Long> issueIds, String operator) {
        if (issueIds == null || issueIds.isEmpty()) {
            throw new DataGovernanceException("问题 ID 列表不能为空");
        }
        List<Map<String, Object>> issues = qualityFixDao.findIssuesByIds(issueIds);
        int generated = 0;
        int executable = 0;
        int needManual = 0;
        List<Map<String, Object>> details = new ArrayList<Map<String, Object>>();

        for (Map<String, Object> issue : issues) {
            ScriptDraft draft = buildScriptDraft(issue);
            if (draft == null) {
                continue;
            }
            QualityFixScript script = new QualityFixScript();
            script.setIssueId(longVal(issue.get("id")));
            script.setIssueGroupId(str(issue.get("issueGroupId")));
            script.setScriptType(draft.scriptType);
            script.setTableOwner(str(issue.get("tableOwner")));
            script.setTableName(str(issue.get("tableName")));
            script.setColumnName(str(issue.get("columnName")));
            script.setScriptContent(draft.content);
            script.setRiskLevel(draft.riskLevel);
            script.setCreateBy(operator);
            qualityFixDao.insertScript(script);
            generated++;
            if (draft.executable) {
                executable++;
            } else {
                needManual++;
            }

            QualityIssueLog logRow = new QualityIssueLog();
            logRow.setIssueId(script.getIssueId());
            logRow.setIssueGroupId(script.getIssueGroupId());
            logRow.setActionType("SCRIPT_GEN");
            logRow.setToStatus("PENDING");
            logRow.setOperator(operator);
            logRow.setRemark("L1 生成脚本 #" + script.getId() + "（" + draft.scriptType + "，风险 "
                    + draft.riskLevel + "）" + (draft.executable ? "，可直接审批执行" : "，含占位符需人工补全"));
            qualityFixDao.insertLog(logRow);

            Map<String, Object> d = new LinkedHashMap<String, Object>();
            d.put("scriptId", script.getId());
            d.put("issueId", script.getIssueId());
            d.put("scriptType", draft.scriptType);
            d.put("executable", draft.executable);
            d.put("riskLevel", draft.riskLevel);
            d.put("note", draft.note);
            details.add(d);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("requested", issueIds.size());
        result.put("generated", generated);
        result.put("executable", executable);
        result.put("needManual", needManual);
        result.put("details", details);
        log.info("L1 脚本生成完成：请求={}, 生成={}, 可执行={}, 需补全={}",
                issueIds.size(), generated, executable, needManual);
        return result;
    }

    /** 分页查询整改脚本 */
    public List<QualityFixScript> listScripts(QualityFixScript query) {
        normalizePage(query);
        return qualityFixDao.selectScriptPage(query);
    }

    /** 统计整改脚本总数 */
    public int countScripts(QualityFixScript query) {
        return qualityFixDao.countScript(query);
    }

    /**
     * 审批脚本（L1，铁律之二：DDL 必须人工审批）。
     *
     * @param id       脚本 ID
     * @param approved true 通过 / false 驳回
     * @param remark   审批意见（驳回时必填）
     * @param operator 审批人
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int approveScript(Long id, boolean approved, String remark, String operator) {
        QualityFixScript script = qualityFixDao.findScriptById(id);
        if (script == null) {
            throw new DataGovernanceException("脚本不存在：id=" + id);
        }
        if (!"PENDING".equals(script.getStatus())) {
            throw new DataGovernanceException("脚本当前状态为 " + script.getStatus() + "，仅待审脚本可审批");
        }
        if (!approved && (remark == null || remark.trim().isEmpty())) {
            throw new DataGovernanceException("驳回必须填写审批意见");
        }
        // 【C3】审批通过前做 Oracle 语法预校验：拦截语法错误脚本，避免"批了一份跑不通的脚本"
        if (approved) {
            String ddl = script.getScriptContent() == null ? "" : script.getScriptContent().trim();
            if (ddl.contains(PLACEHOLDER_MARK)) {
                throw new DataGovernanceException("脚本含未补全的占位符（<...>），请人工补全后再审批");
            }
            String syntaxError = validateSyntax(ddl);
            if (syntaxError != null) {
                throw new DataGovernanceException("脚本未通过 Oracle 预校验（语法/对象状态），已阻止审批："
                        + truncate(syntaxError, 300));
            }
        }
        String status = approved ? "APPROVED" : "REJECTED";
        int n = qualityFixDao.approveScript(id, status, operator, remark);

        QualityIssueLog logRow = new QualityIssueLog();
        logRow.setIssueId(script.getIssueId());
        logRow.setIssueGroupId(script.getIssueGroupId());
        logRow.setActionType("SCRIPT_APPROVE");
        logRow.setToStatus(status);
        logRow.setOperator(operator);
        logRow.setRemark("L1 脚本 #" + id + " " + (approved ? "审批通过" : "已驳回")
                + (remark == null || remark.isEmpty() ? "" : "：" + remark));
        qualityFixDao.insertLog(logRow);

        log.info("L1 脚本审批：id={}, status={}, operator={}", id, status, operator);
        return n;
    }

    /**
     * 执行已审批的脚本（L1）。
     *
     * <p><b>三重防线</b>：① 状态必须为 APPROVED；
     * ② 脚本内容必须匹配白名单正则（仅 {@code CREATE INDEX}）；
     * ③ 内容不得含占位符。任一不满足即拒绝，避免误执行或注入。</p>
     *
     * @param id       脚本 ID
     * @param operator 执行人
     * @return 结果：scriptId / status / result
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> executeScript(Long id, String operator) {
        QualityFixScript script = qualityFixDao.findScriptById(id);
        if (script == null) {
            throw new DataGovernanceException("脚本不存在：id=" + id);
        }
        if (!"APPROVED".equals(script.getStatus())) {
            throw new DataGovernanceException("脚本当前状态为 " + script.getStatus() + "，仅审批通过的脚本可执行");
        }
        String ddl = script.getScriptContent() == null ? "" : script.getScriptContent().trim();
        if (ddl.contains(PLACEHOLDER_MARK)) {
            throw new DataGovernanceException("脚本含未补全的占位符（<...>），请人工补全后再执行");
        }
        if (!EXECUTABLE_DDL.matcher(ddl).matches()) {
            throw new DataGovernanceException("该脚本不在自动执行白名单内（仅支持 CREATE INDEX），"
                    + "请由 DBA 手工执行并回填执行结果");
        }
        // JDBC 单语句不接受末尾分号（否则 Oracle 报 ORA-02158 invalid CREATE INDEX option），
        // 白名单校验允许分号以兼容"从 SQL 客户端复制"的习惯写法，执行前需去掉
        String executableDdl = ddl.replaceAll(";\\s*$", "").trim();

        // 【C3】第 4 道防线：执行前再做一次 Oracle 语法预校验（防人工改坏后直接执行）
        String syntaxError = validateSyntax(executableDdl);
        if (syntaxError != null) {
            throw new DataGovernanceException("脚本未通过 Oracle 预校验（语法/对象状态），已阻止执行："
                    + truncate(syntaxError, 300));
        }

        String status;
        String resultText;
        try {
            jdbcTemplate.execute(executableDdl);
            status = "EXECUTED";
            resultText = "执行成功：" + ddl;
            log.info("L1 脚本已执行：id={}, ddl={}", id, executableDdl);

            // 执行成功 → 关联问题推进到待复检
            if (script.getIssueId() != null) {
                qualityFixDao.updateIssue(script.getIssueId(), "PENDING_VERIFY", null, null);
            }
        } catch (Exception e) {
            status = "FAILED";
            resultText = "执行失败：" + e.getMessage();
            log.error("L1 脚本执行失败：id={}, ddl={}", id, executableDdl, e);
        }
        qualityFixDao.finishScriptExecution(id, status, operator, truncate(resultText, 900));

        QualityIssueLog logRow = new QualityIssueLog();
        logRow.setIssueId(script.getIssueId());
        logRow.setIssueGroupId(script.getIssueGroupId());
        logRow.setActionType("SCRIPT_EXECUTE");
        logRow.setToStatus(status);
        logRow.setOperator(operator);
        logRow.setRemark("L1 脚本 #" + id + " 执行结果：" + status + "（" + truncate(resultText, 300) + "）");
        qualityFixDao.insertLog(logRow);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("scriptId", id);
        result.put("status", status);
        result.put("result", resultText);
        return result;
    }

    // ==================== 四、L2 工单 ====================

    /**
     * 派发整改工单（L2）。
     *
     * @param issueIds 问题 ID 列表
     * @param dueDays  整改期限（天），默认 15
     * @param operator 操作人
     * @return 结果：requested / created / unassigned
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createOrders(List<Long> issueIds, Integer dueDays, String operator) {
        if (issueIds == null || issueIds.isEmpty()) {
            throw new DataGovernanceException("问题 ID 列表不能为空");
        }
        int days = (dueDays == null || dueDays <= 0) ? 15 : dueDays;
        List<Map<String, Object>> issues = qualityFixDao.findIssuesByIds(issueIds);
        int created = 0;
        int unassigned = 0;
        List<Map<String, Object>> details = new ArrayList<Map<String, Object>>();

        for (Map<String, Object> issue : issues) {
            Long issueId = longVal(issue.get("id"));
            String owner = str(issue.get("tableOwner"));
            String table = str(issue.get("tableName"));
            String column = str(issue.get("columnName"));
            String issueType = str(issue.get("issueType"));

            Map<String, Object> who = resolveAssignee(owner, table);
            String dept = str(who.get("deptName"));
            String assignee = str(who.get("assignee"));
            String source = str(who.get("source"));
            if ("UNASSIGNED".equals(source)) {
                unassigned++;
            }

            QualityFixOrder order = new QualityFixOrder();
            order.setIssueId(issueId);
            order.setIssueGroupId(str(issue.get("issueGroupId")));
            order.setTitle("【数据质量整改】" + issueTypeText(issueType) + " - " + table
                    + (column == null || column.isEmpty() ? "" : "." + column));
            order.setTableOwner(owner);
            order.setTableName(table);
            order.setColumnName(column);
            order.setIssueType(issueType);
            order.setFixMode(str(issue.get("fixMode")));
            order.setAssigneeDept(dept);
            order.setAssignee(assignee);
            order.setAssignSource(source);
            order.setDueDate(dueDateAfter(days));
            order.setCreateBy(operator);
            qualityFixDao.insertOrder(order);
            created++;

            // 问题推进到已派单 + 回填责任人
            qualityFixDao.updateIssue(issueId, "ASSIGNED",
                    assignee == null || assignee.isEmpty() ? null : assignee,
                    dept == null || dept.isEmpty() ? null : dept);

            QualityIssueLog logRow = new QualityIssueLog();
            logRow.setIssueId(issueId);
            logRow.setIssueGroupId(order.getIssueGroupId());
            logRow.setActionType("ORDER_CREATE");
            logRow.setFromStatus(str(issue.get("status")));
            logRow.setToStatus("ASSIGNED");
            logRow.setOperator(operator);
            logRow.setRemark("L2 派发工单 #" + order.getId() + "，责任方="
                    + ("UNASSIGNED".equals(source) ? "未解析到（待人工指派）" : dept + "/" + assignee)
                    + "，来源=" + source + "，期限=" + order.getDueDate());
            qualityFixDao.insertLog(logRow);

            Map<String, Object> d = new LinkedHashMap<String, Object>();
            d.put("orderId", order.getId());
            d.put("issueId", issueId);
            d.put("assignSource", source);
            d.put("dueDate", order.getDueDate());
            details.add(d);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("requested", issueIds.size());
        result.put("created", created);
        result.put("unassigned", unassigned);
        result.put("details", details);
        log.info("L2 工单派发完成：请求={}, 创建={}, 未解析责任人={}", issueIds.size(), created, unassigned);
        return result;
    }

    /** 分页查询整改工单 */
    // ==================== 五、问题族一键整改（C2） ====================

    /**
     * 按问题族一键生成整改脚本（C2）。
     *
     * <p>把族键展开为族内「未闭环」问题的 ID 列表，复用 {@link #generateScripts} 批量生成。
     * 问题族的作用就是把万级明细收敛为个位数操作入口，免去逐条勾选。</p>
     *
     * @param familyKey 问题族键（ROOT_CAUSE_KEY，如 {@code ORPHAN_TABLE@CPS_MDS}）
     * @param operator  操作人
     * @return 生成结果（同 generateScripts，另附 familyKey / expandedIssueCount）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> generateScriptsByFamily(String familyKey, String operator) {
        List<Long> ids = expandFamilyIssues(familyKey, "生成脚本");
        Map<String, Object> result = generateScripts(ids, operator);
        result.put("familyKey", familyKey);
        result.put("expandedIssueCount", ids.size());
        log.info("按问题族生成脚本：familyKey={}, 展开问题数={}, 生成={}", familyKey, ids.size(), result.get("generated"));
        return result;
    }

    /**
     * 按问题族一键派发整改工单（C2）。
     *
     * @param familyKey 问题族键（ROOT_CAUSE_KEY）
     * @param dueDays   整改期限（天），默认 15
     * @param operator  操作人
     * @return 派单结果（同 createOrders，另附 familyKey / expandedIssueCount）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> createOrdersByFamily(String familyKey, Integer dueDays, String operator) {
        List<Long> ids = expandFamilyIssues(familyKey, "派发工单");
        Map<String, Object> result = createOrders(ids, dueDays, operator);
        result.put("familyKey", familyKey);
        result.put("expandedIssueCount", ids.size());
        log.info("按问题族派发工单：familyKey={}, 展开问题数={}, 创建={}", familyKey, ids.size(), result.get("created"));
        return result;
    }

    /**
     * 展开问题族为「未闭环」问题 ID 列表（C2）。
     *
     * @param familyKey 问题族键
     * @param action    动作名（仅用于错误提示文案）
     * @return 问题 ID 列表
     */
    private List<Long> expandFamilyIssues(String familyKey, String action) {
        if (familyKey == null || familyKey.trim().isEmpty()) {
            throw new DataGovernanceException("问题族键不能为空");
        }
        List<Long> ids = qualityFixDao.findIssueIdsByFamilyKey(familyKey.trim());
        if (ids == null || ids.isEmpty()) {
            throw new DataGovernanceException("问题族 [" + familyKey + "] 下没有待处理的问题（可能已全部闭环），无法" + action);
        }
        return ids;
    }

    // ==================== 六、脚本 Oracle 语法预校验（C3） ====================

    /**
     * 脚本 Oracle 语法预校验（C3）。
     *
     * <p><b>为什么不用 {@code prepareStatement}</b>：Oracle JDBC 对 DDL 不会在 prepare 阶段
     * 送到数据库解析（驱动延迟到 execute 才发），因此 {@code CREATE INDEXE ...} 这类拼写错误
     * 检测不出来，会给出"语法通过"的假象（已实测验证）。</p>
     *
     * <p>改用 {@code DBMS_SQL.PARSE}：<b>服务端只解析、不执行</b>，是 Oracle 官方推荐的
     * "校验 SQL 语法"方式（SQL Developer / Toad 的语法检查同源）。DDL 同样适用，
     * 且不会产生任何副作用（与"临时执行再回滚"不同——DDL 会隐式提交，绝不可试执行）。</p>
     *
     * <p>注意：含占位符（{@code <...>}）的草稿脚本必然无法通过解析，调用方需先判断占位符并跳过校验。</p>
     *
     * @param sql 脚本内容
     * @return {@code null} 表示语法通过；否则返回错误信息
     */
    private String validateSyntax(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return "脚本内容为空";
        }
        // JDBC 单语句不接受末尾分号，校验前先去掉（与执行逻辑保持一致）
        String ddl = sql.replaceAll(";\\s*$", "").trim();
        String plsql = "DECLARE c INTEGER; BEGIN c := DBMS_SQL.OPEN_CURSOR;"
                + " DBMS_SQL.PARSE(c, ?, DBMS_SQL.NATIVE); DBMS_SQL.CLOSE_CURSOR(c); END;";
        Connection conn = null;
        try {
            conn = jdbcTemplate.getDataSource().getConnection();
            try (CallableStatement cs = conn.prepareCall(plsql)) {
                cs.setString(1, ddl);
                cs.execute();
            }
            return null;
        } catch (Exception e) {
            return e.getMessage();
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (Exception ignore) {
                    // 释放连接失败无需处理
                }
            }
        }
    }

    /**
     * 校验指定脚本的 Oracle 语法（C3），供前端在审批前预览。
     *
     * @param id 脚本 ID
     * @return scriptId / hasPlaceholder / syntaxOk / error
     */
    public Map<String, Object> validateScript(Long id) {
        QualityFixScript script = qualityFixDao.findScriptById(id);
        if (script == null) {
            throw new DataGovernanceException("脚本不存在：id=" + id);
        }
        String ddl = script.getScriptContent() == null ? "" : script.getScriptContent().trim();
        boolean hasPlaceholder = ddl.contains(PLACEHOLDER_MARK);
        String error = hasPlaceholder ? "脚本含未补全的占位符（<...>），无法通过语法校验" : validateSyntax(ddl);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("scriptId", id);
        result.put("hasPlaceholder", hasPlaceholder);
        result.put("syntaxOk", error == null);
        result.put("error", error);
        return result;
    }

    public List<QualityFixOrder> listOrders(QualityFixOrder query) {
        normalizePage(query);
        return qualityFixDao.selectOrderPage(query);
    }

    /** 统计整改工单总数 */
    public int countOrders(QualityFixOrder query) {
        return qualityFixDao.countOrder(query);
    }

    /**
     * 回填整改反馈（L2）→ 工单进入待复检。
     *
     * @param id       工单 ID
     * @param feedback 反馈内容
     * @param operator 反馈人
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int feedbackOrder(Long id, String feedback, String operator) {
        QualityFixOrder order = qualityFixDao.findOrderById(id);
        if (order == null) {
            throw new DataGovernanceException("工单不存在：id=" + id);
        }
        if ("CLOSED".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            throw new DataGovernanceException("工单已" + ("CLOSED".equals(order.getStatus()) ? "关闭" : "取消") + "，不能再次反馈");
        }
        if (feedback == null || feedback.trim().isEmpty()) {
            throw new DataGovernanceException("反馈内容不能为空");
        }
        int n = qualityFixDao.feedbackOrder(id, feedback, operator);
        // 问题同步进入待复检
        if (order.getIssueId() != null) {
            qualityFixDao.updateIssue(order.getIssueId(), "PENDING_VERIFY", null, null);
        }

        QualityIssueLog logRow = new QualityIssueLog();
        logRow.setIssueId(order.getIssueId());
        logRow.setIssueGroupId(order.getIssueGroupId());
        logRow.setActionType("ORDER_FEEDBACK");
        logRow.setToStatus("VERIFYING");
        logRow.setOperator(operator);
        logRow.setRemark("L2 工单 #" + id + " 反馈：" + truncate(feedback, 300));
        qualityFixDao.insertLog(logRow);
        return n;
    }

    /**
     * 复检工单（L2 闭环）——复用检查引擎的 {@code isIssueStillPresent}。
     *
     * <p>复检通过 → 工单关闭 + 问题关闭（闭环）；
     * 复检不通过 → 工单退回 {@code ASSIGNED}，问题退回 {@code FIXING}，
     * 说明"反馈已修但实际未修"，避免假闭环。</p>
     *
     * @param id       工单 ID
     * @param remark   复检说明（不通过时建议填写）
     * @param operator 复检人
     * @return 结果：orderId / passed / status / reason
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> recheckOrder(Long id, String remark, String operator) {
        QualityFixOrder order = qualityFixDao.findOrderById(id);
        if (order == null) {
            throw new DataGovernanceException("工单不存在：id=" + id);
        }
        if ("CLOSED".equals(order.getStatus())) {
            throw new DataGovernanceException("工单已关闭，无需复检");
        }

        boolean stillPresent = qualityCheckService.isIssueStillPresent(
                order.getIssueType(), order.getTableName(), order.getColumnName());
        boolean passed = !stillPresent;

        String status = passed ? "CLOSED" : "ASSIGNED";
        String reason = passed
                ? "复检通过：问题已不再出现"
                : "复检不通过：问题仍然存在，已退回责任方继续整改";
        qualityFixDao.verifyOrder(id, status, reason + (remark == null || remark.isEmpty() ? "" : "（" + remark + "）"), operator);

        if (order.getIssueId() != null) {
            qualityFixDao.updateIssue(order.getIssueId(),
                    passed ? "CLOSED" : "FIXING", null, null);
        }

        QualityIssueLog logRow = new QualityIssueLog();
        logRow.setIssueId(order.getIssueId());
        logRow.setIssueGroupId(order.getIssueGroupId());
        logRow.setActionType("RECHECK");
        logRow.setToStatus(passed ? "CLOSED" : "FIXING");
        logRow.setOperator(operator);
        logRow.setRemark("L2 工单 #" + id + " 复检：" + reason);
        qualityFixDao.insertLog(logRow);

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("orderId", id);
        result.put("passed", passed);
        result.put("status", status);
        result.put("reason", reason);
        log.info("L2 工单复检：id={}, passed={}, operator={}", id, passed, operator);
        return result;
    }

    // ==================== 五、概览与时间线 ====================

    /**
     * 整改闭环概览：脚本与工单的分状态统计、超期数。
     *
     * @return 概览数据
     */
    public Map<String, Object> getOverview() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> scripts = qualityFixDao.countScriptByStatus();
        List<Map<String, Object>> orders = qualityFixDao.countOrderByStatus();

        int scriptTotal = 0;
        int scriptPending = 0;
        int scriptExecuted = 0;
        for (Map<String, Object> s : scripts) {
            int c = intVal(s.get("cnt"));
            scriptTotal += c;
            String st = str(s.get("status"));
            if ("PENDING".equals(st)) {
                scriptPending = c;
            } else if ("EXECUTED".equals(st)) {
                scriptExecuted = c;
            }
        }
        int orderTotal = 0;
        int orderClosed = 0;
        int orderOverdue = 0;
        for (Map<String, Object> o : orders) {
            int c = intVal(o.get("cnt"));
            orderTotal += c;
            orderOverdue += intVal(o.get("overdue"));
            if ("CLOSED".equals(str(o.get("status")))) {
                orderClosed = c;
            }
        }

        result.put("scriptGroups", scripts);
        result.put("orderGroups", orders);
        result.put("scriptTotal", scriptTotal);
        result.put("scriptPending", scriptPending);
        result.put("scriptExecuted", scriptExecuted);
        result.put("orderTotal", orderTotal);
        result.put("orderClosed", orderClosed);
        result.put("orderOverdue", orderOverdue);
        return result;
    }

    /**
     * 查询问题的整改时间线（流转日志）。
     *
     * @param issueId 问题 ID
     * @param limit   返回条数上限
     * @return 日志列表
     */
    public List<QualityIssueLog> getIssueTimeline(Long issueId, int limit) {
        if (issueId == null) {
            throw new DataGovernanceException("问题 ID 不能为空");
        }
        return qualityFixDao.findLogsByIssueId(issueId, limit <= 0 ? 50 : limit);
    }

    // ==================== 六、内部工具 ====================

    /** 脚本草稿：内容 + 类型 + 风险 + 是否可直接执行 + 提示 */
    private static class ScriptDraft {
        String scriptType;
        String content;
        String riskLevel;
        boolean executable;
        String note;

        ScriptDraft(String scriptType, String content, String riskLevel, boolean executable, String note) {
            this.scriptType = scriptType;
            this.content = content;
            this.riskLevel = riskLevel;
            this.executable = executable;
            this.note = note;
        }
    }

    /**
     * 依问题类型生成 DDL 草稿。
     *
     * <p>只有建索引可以完全生成；外键/主键/命名/类型因缺少必要上下文
     * （父表、主键组成、目标列名、目标类型），只能给含占位符的草稿，
     * 强制人工补全——这是对"不可逆 DDL"的保守处理。</p>
     */
    private ScriptDraft buildScriptDraft(Map<String, Object> issue) {
        String issueType = str(issue.get("issueType"));
        String owner = str(issue.get("tableOwner"));
        String table = str(issue.get("tableName"));
        String column = str(issue.get("columnName"));
        if (issueType == null || table == null || table.isEmpty()) {
            return null;
        }
        String qualified = (owner == null || owner.isEmpty()) ? table : owner + "." + table;
        String col = (column == null || column.isEmpty()) ? "<字段名>" : column;

        if ("MISSING_INDEX".equals(issueType)) {
            String idxName = "IDX_" + table + "_" + (column == null ? "" : column);
            return new ScriptDraft("CREATE_INDEX",
                    "CREATE INDEX " + idxName + " ON " + qualified + "(" + col + ");",
                    "LOW", true,
                    "索引名按 IDX_表名_字段名 生成，可按命名规范调整后再审批");
        }
        if ("MISSING_FOREIGN_KEY".equals(issueType)) {
            return new ScriptDraft("ADD_CONSTRAINT",
                    "-- 注意：外键缺失为命名推断结果，平台无法确定被引用的父表/父字段，须人工补全\n"
                            + "ALTER TABLE " + qualified + " ADD CONSTRAINT FK_" + table + "_" + (column == null ? "COL" : column) + "\n"
                            + "  FOREIGN KEY (" + col + ") REFERENCES <父表>(<父字段>);",
                    "HIGH", false,
                    "父表未知，必须人工确认后补全占位符");
        }
        if ("MISSING_PRIMARY_KEY".equals(issueType)) {
            return new ScriptDraft("ADD_CONSTRAINT",
                    "ALTER TABLE " + qualified + " ADD CONSTRAINT PK_" + table + " PRIMARY KEY (<主键字段列表>);",
                    "HIGH", false,
                    "主键组成字段未知，必须人工确认");
        }
        if ("NAMING_CONVENTION".equals(issueType)) {
            return new ScriptDraft("OTHER",
                    "ALTER TABLE " + qualified + " RENAME COLUMN " + col + " TO <新列名>;",
                    "MEDIUM", false,
                    "新列名需符合命名规范，必须人工确认（改列名可能影响应用代码）");
        }
        if ("TYPE_MISMATCH".equals(issueType)) {
            return new ScriptDraft("MODIFY_TYPE",
                    "ALTER TABLE " + qualified + " MODIFY (" + col + " <目标类型>);",
                    "HIGH", false,
                    "目标类型需结合标准与业务确认；改类型可能造成数据截断");
        }
        // 非结构类问题（如孤表、空值率）不通过脚本整改，走 L2 工单
        return null;
    }

    /** 问题类型中文名 */
    private String issueTypeText(String type) {
        if (type == null) {
            return "未知";
        }
        switch (type.toUpperCase()) {
            case "MISSING_FOREIGN_KEY": return "缺少外键";
            case "MISSING_PRIMARY_KEY": return "缺少主键";
            case "MISSING_INDEX":       return "缺少索引";
            case "ORPHAN_TABLE":        return "孤立表";
            case "NAMING_CONVENTION":   return "命名违规";
            case "TYPE_MISMATCH":       return "类型不匹配";
            case "NULL_RATE":           return "空值率";
            case "MISSING_COMMENT":     return "缺少注释";
            default:                    return type;
        }
    }

    /** 生成 N 天后的日期字符串（yyyy-MM-dd） */
    private String dueDateAfter(int days) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.add(java.util.Calendar.DAY_OF_MONTH, days);
        return new java.text.SimpleDateFormat("yyyy-MM-dd").format(cal.getTime());
    }

    /** 分页参数兜底与上限保护 */
    private void normalizePage(Object query) {
        if (query instanceof QualityFixScript) {
            QualityFixScript q = (QualityFixScript) query;
            if (q.getPageNum() == null || q.getPageNum() < 1) { q.setPageNum(1); }
            if (q.getPageSize() == null || q.getPageSize() < 1) { q.setPageSize(20); }
            if (q.getPageSize() > 200) { q.setPageSize(200); }
        } else if (query instanceof QualityFixOrder) {
            QualityFixOrder q = (QualityFixOrder) query;
            if (q.getPageNum() == null || q.getPageNum() < 1) { q.setPageNum(1); }
            if (q.getPageSize() == null || q.getPageSize() < 1) { q.setPageSize(20); }
            if (q.getPageSize() > 200) { q.setPageSize(200); }
        }
    }

    /** 字符串截断 */
    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private String str(Object o) {
        return o == null ? null : o.toString();
    }

    private Long longVal(Object o) {
        if (o instanceof Number) {
            return ((Number) o).longValue();
        }
        return o == null ? null : Long.valueOf(o.toString());
    }

    private int intVal(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }
}
