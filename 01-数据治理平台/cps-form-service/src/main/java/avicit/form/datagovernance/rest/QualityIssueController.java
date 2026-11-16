package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.dto.QualityCheckRunRequest;
import avicit.form.datagovernance.dto.QualityIssueMarkFixedRequest;
import avicit.form.datagovernance.entity.QualityCheckTask;
import avicit.form.datagovernance.entity.QualityIssue;
import avicit.form.datagovernance.service.IQualityIssueService;
import avicit.form.datagovernance.service.QualityCheckService;
import avicit.form.datagovernance.service.QualityCheckTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * 数据质量问题 Controller （V3.0.3 增强：接入真正检查引擎 + 统计报表 + 任务历史）
 *
 * <p>继承 {@link BaseController}，复用通用响应工具方法；
 * 同时保留质量问题特有的业务端点：分页查询、问题验证、状态变更、
 * 质量检查执行、统计报表、检查任务历史等。</p>
 *
 * <p><b>迁移说明（P0）</b>：原 Controller 直接 @Autowired QualityIssueService，
 * 现改为通过 IService 接口注入并绑定到父类，统一进入 BaseController 体系。
 *
 * <p><b>迁移说明（P3-2）</b>：runQualityCheck/check 端点的请求体由 Map 替换为
 * {@link QualityCheckRunRequest}，添加 @Valid 校验；
 * markAsFixed 端点的请求体由 Map 替换为 {@link QualityIssueMarkFixedRequest}。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-04
 */
@RestController
@RequestMapping("/api/form/quality/issues")
public class QualityIssueController extends BaseController<IQualityIssueService, QualityIssue> {

    private static final Logger log = LoggerFactory.getLogger(QualityIssueController.class);

    /** 质量问题 Service（注入后绑定到父类） */
    @Autowired
    private IQualityIssueService qualityIssueService;

    /** 质量检查 Service（执行检查引擎） */
    @Autowired
    private QualityCheckService qualityCheckService;

    /** 质量检查任务 Service（创建/更新任务记录） */
    @Autowired
    private QualityCheckTaskService qualityCheckTaskService;

    /** 通用异步任务线程池（AsyncConfig#taskExecutor），承载耗时质量检查 */
    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    /**
     * 注入 Service 并绑定到父类，使父类通用方法可访问 service 字段
     */
    @Autowired
    public void configure() {
        setService(this.qualityIssueService);
    }

    // ==================== 问题查询 ====================

    /**
     * 分页查询质量问题列表
     *
     * <p>GET /api/form/quality/issues?status=&amp;issueType=&amp;tablespace=&amp;keyword=&amp;tableName=&amp;ruleName=&amp;rootCauseKey=&amp;pageNum=&amp;pageSize</p>
     * <p>V3.1 增强：透传 issueType/tablespace/keyword，与前端 IssuesView 筛选条件对齐。</p>
     * <p>问题族下钻增强：新增 rootCauseKey（问题类型@所属库）精确过滤 —— 所属库取 TABLE_OWNER，
     * 与 tablespace 参数（TABLESPACE_NAME）不等值，故不能用 tablespace 代替。</p>
     * <p>任务关联增强（方案A）：taskId = 该任务"最近命中"的问题（LAST_TASK_ID，任务详情下钻用）；
     * firstTaskId = 该任务"首次发现"的问题（FIRST_TASK_ID，用于区分新增 / 复现）。</p>
     */
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> listIssues(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String tableName,
            @RequestParam(required = false) String ruleName,
            @RequestParam(required = false) String issueType,
            @RequestParam(required = false) String tablespace,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String rootCauseKey,
            @RequestParam(required = false) Long taskId,
            @RequestParam(required = false) Long firstTaskId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        List<Map<String, Object>> issues = qualityIssueService.listIssues(
                status, tableName, ruleName, issueType, tablespace, keyword, rootCauseKey, taskId, firstTaskId, pageNum, pageSize);
        int total = qualityIssueService.countIssues(status, tableName, ruleName, issueType, tablespace, keyword, rootCauseKey, taskId, firstTaskId);
        return ApiResponse.page(issues, total, pageNum, pageSize);
    }

    /**
     * 通用状态变更（V3.1 新增，供前端 resolveIssue 使用）
     *
     * <p>PUT /api/form/quality/issues/status/{id}?status=OPEN|FIXED|IGNORED</p>
     */
    @PutMapping("/status/{id}")
    public ApiResponse<?> changeStatus(@PathVariable Long id,
                                       @RequestParam String status) {
        QualityIssue entity = new QualityIssue();
        entity.setId(id);
        entity.setStatus(status);
        qualityIssueService.resolveIssue(entity);
        return ApiResponse.success(true, "状态已更新为 " + status);
    }

    /**
     * 批量状态变更（V3.1 新增，供前端 batchResolve 使用）
     *
     * <p>POST /api/form/quality/issues/batch-status</p>
     * <p>请求体：{"ids": [1,2,3], "status": "FIXED"}</p>
     */
    @PostMapping("/batch-status")
    public ApiResponse<?> batchChangeStatus(@RequestBody Map<String, Object> body) {
        Object idsObj = body.get("ids");
        String status = body.get("status") != null ? body.get("status").toString() : "FIXED";
        List<Long> ids = new ArrayList<>();
        if (idsObj instanceof List) {
            for (Object o : (List<?>) idsObj) {
                if (o instanceof Number) {
                    ids.add(((Number) o).longValue());
                } else if (o != null) {
                    try { ids.add(Long.valueOf(o.toString())); } catch (NumberFormatException ignored) { }
                }
            }
        }
        if (ids.isEmpty()) {
            return ApiResponse.fail("ids 不能为空");
        }
        qualityIssueService.batchResolveIssues(ids, status);
        return ApiResponse.success(true, "已批量更新 " + ids.size() + " 条问题状态为 " + status);
    }

    /**
     * 按表名分页查询问题
     *
     * <p>GET /api/form/quality/issues/by-table</p>
     */
    @GetMapping("/by-table")
    public ApiResponse<List<Map<String, Object>>> listIssuesByTable(
            @RequestParam String tableName,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        List<Map<String, Object>> issues = qualityIssueService.listIssuesByTable(tableName, pageNum, pageSize);
        int total = qualityIssueService.countIssuesByTable(tableName);
        return ApiResponse.page(issues, total, pageNum, pageSize);
    }

    /**
     * 获取质量问题详情
     *
     * <p>GET /api/form/quality/issues/{id}</p>
     */
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getIssueDetail(@PathVariable Long id) {
        return ApiResponse.success(qualityIssueService.getIssueDetail(id));
    }

    /**
     * 验证问题修复
     *
     * <p>POST /api/form/quality/issues/verify-fix/{id}</p>
     */
    @PostMapping("/verify-fix/{id}")
    public ApiResponse<?> verifyFix(@PathVariable Long id) {
        Map<String, Object> result = qualityIssueService.verifyIssueFix(id);
        Object verifiedObj = result.get("verified");
        boolean verified = verifiedObj instanceof Boolean ? (Boolean) verifiedObj : false;
        String reason = result.get("reason") != null ? result.get("reason").toString() : "";
        if (verified) {
            return ApiResponse.success(reason);
        } else {
            return ApiResponse.fail(reason);
        }
    }

    /**
     * 手动标记问题为已修复
     *
     * <p>PUT /api/form/quality/issues/mark-fixed/{id}</p>
     * <p>P3-2：入参由 Map 替换为 {@link QualityIssueMarkFixedRequest}，DTO 直传 Service</p>
     */
    @PutMapping("/mark-fixed/{id}")
    public ApiResponse<?> markAsFixed(@PathVariable Long id,
                                      @RequestBody(required = false) QualityIssueMarkFixedRequest request) {
        // 直接调用 Service 的 DTO 重载方法，无需在 Controller 进行 DTO→Map 转换
        qualityIssueService.markAsFixed(id, request);
        return ApiResponse.success("标记成功");
    }

    /**
     * 忽略问题
     *
     * <p>PUT /api/form/quality/issues/ignore/{id}</p>
     */
    @PutMapping("/ignore/{id}")
    public ApiResponse<?> ignoreIssue(@PathVariable Long id) {
        qualityIssueService.ignoreIssue(id);
        return ApiResponse.success("已忽略");
    }

    // ==================== 问题族与状态机（P0-7 / P0-8 新增） ====================

    /**
     * 查询问题族列表。
     *
     * <p>GET /api/form/quality/issues/families</p>
     * <p>按"问题类型@所属库"聚合，把万级明细收敛为个位数问题族，
     * 供「质量问题」栏目族视图使用。</p>
     */
    @GetMapping("/families")
    public ApiResponse<List<Map<String, Object>>> listIssueFamilies() {
        return ApiResponse.success(qualityIssueService.listIssueFamilies());
    }

    /**
     * 重算问题族归属。
     *
     * <p>POST /api/form/quality/issues/refresh-families</p>
     * <p>刷新 ISSUE_GROUP_ID / AFFECTED_COUNT / FIX_MODE。
     * 建议每次质量检查执行完成后调用，使新增问题自动归族。</p>
     */
    @PostMapping("/refresh-families")
    public ApiResponse<Map<String, Object>> refreshIssueFamilies() {
        return ApiResponse.success(qualityIssueService.refreshIssueFamilies());
    }

    /**
     * 计算数据质量分（拍板定案：按问题族加权扣分）。
     *
     * <p>GET /api/form/quality/issues/score</p>
     * <p>算法：{@code MAX(0, 100 - Σ_族[权重×(1+log10(受影响对象数))])}，
     * 权重 HIGH=3/MEDIUM=2/LOW=1，已闭环族不扣分。返回总分、等级与各族扣分明细，
     * 供「质量总览」驾驶舱展示（分数可解释、可回溯）。</p>
     */
    @GetMapping("/score")
    public ApiResponse<Map<String, Object>> getQualityScore() {
        return ApiResponse.success(qualityIssueService.getQualityScore());
    }

    /**
     * 运营指标（B3）：质量维度覆盖 / 整改自动化占比 / 检查任务成功率。
     *
     * <p>GET /api/form/quality/issues/operation-metrics</p>
     * <p>维度口径（六维 + 量级扩展）：完整性 / 有效性 / 一致性 / 唯一性 / 准确性 / 时效性 / 量级；
     * 未覆盖的维度也会返回（covered=false），用于暴露尚未覆盖的质量维度。</p>
     */
    @GetMapping("/operation-metrics")
    public ApiResponse<Map<String, Object>> getOperationMetrics() {
        return ApiResponse.success(qualityIssueService.getOperationMetrics());
    }

    /**
     * 获取问题状态机定义。
     *
     * <p>GET /api/form/quality/issues/status-machine</p>
     * <p>返回全部受支持状态、中文名与流转表，供前端渲染状态选择器，
     * 避免前后端状态字典不一致。</p>
     */
    @GetMapping("/status-machine")
    public ApiResponse<Map<String, Object>> getStatusMachine() {
        return ApiResponse.success(qualityIssueService.getStatusMachine());
    }

    // ==================== 质量检查执行（可被定时任务外部调用） ====================

    /**
     * 执行质量检查（V3.0.3：接入真正的检查引擎 + 任务追踪）。
     *
     * <p>适合公司内网定时任务模块调用：填写此 URL + POST 方法 + 执行频次即可实现日常化检查。</p>
     *
     * <p><b>V3.1 异步化改造</b>：全量/大范围检查耗时超过前端 HTTP 超时阈值，
     * 改为「先创建任务记录 → 提交 taskExecutor 异步执行 → 立即返回 RUNNING」，
     * 前端凭 taskId 轮询 {@code GET /check-tasks/{id}} 获取进度与结果。</p>
     *
     * <h3>请求参数</h3>
     * <pre>
     * {
     *   "scopeType": "ALL",        // ALL / TABLESPACE / TABLE
     *   "scopeConfig": "",         // JSON: tablespaces[] 或 tables[{ts,tn}]
     *   "ruleTypes": "",           // 逗号分隔规则类型，空=全部
     *   "operator": "SYSTEM"
     * }
     * </pre>
     *
     * <h3>返回值</h3>
     * <pre>
     * {
     *   "success": true,
     *   "data": {
     *     "taskId": 123,
     *     "status": "RUNNING",
     *     "message": "检查已提交，任务执行中"
     *   }
     * }
     * </pre>
     */
    @PostMapping("/run-check")
    public ApiResponse<Map<String, Object>> runQualityCheck(@RequestBody @Valid QualityCheckRunRequest request) {
        // 默认范围取「按监控条目」（MONITOR_CONFIG）而非全库：
        // A1 起"检查严格按监控条目执行"是本模块的核心原则，全库扫描（ALL）只应在显式指定时使用——
        // 它不受条目声明约束，会产出大量推断类问题（如命名推断的 MISSING_FOREIGN_KEY），污染数据口径。
        String scopeType = request.getScopeType() != null && !request.getScopeType().trim().isEmpty()
                ? request.getScopeType() : QualityCheckService.SCOPE_TYPE_MONITOR_CONFIG;
        String scopeConfig = request.getScopeConfig() != null ? request.getScopeConfig() : "";
        String ruleTypesStr = request.getRuleTypes() != null ? request.getRuleTypes() : "";
        String operator = request.getOperator() != null ? request.getOperator() : "SYSTEM";

        // 0. 【P1-6】回收僵尸任务：把超过超时阈值仍 RUNNING 的历史任务置为 FAILED，
        //    避免"永远执行中"的记录污染任务列表（轻量 UPDATE，失败不影响本次检查）
        try {
            qualityCheckTaskService.reclaimZombieTasks();
        } catch (Exception e) {
            log.warn("僵尸任务回收失败（不影响本次检查）: {}", e.getMessage());
        }

        // 1. 创建任务记录（异步线程按此 taskId 更新进度/结果）
        Long taskId = qualityCheckTaskService.createTask(
                "质量检查-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date()),
                "MANUAL", scopeType, scopeConfig, ruleTypesStr,
                0, 0, operator);
        if (taskId == null || taskId == 0L) {
            return ApiResponse.fail("创建检查任务失败，请稍后重试");
        }

        // 2. 异步执行检查（taskExecutor 线程池，@Transactional 在异步线程内生效）
        final Long submitTaskId = taskId;
        taskExecutor.execute(() -> {
            try {
                qualityCheckService.runQualityCheck(scopeType, scopeConfig, ruleTypesStr, operator, submitTaskId);
            } catch (Exception e) {
                log.error("异步质量检查异常: taskId={}", submitTaskId, e);
            }
        });

        // 3. 立即返回，前端凭 taskId 轮询
        Map<String, Object> data = new HashMap<>();
        data.put("taskId", taskId);
        data.put("status", "RUNNING");
        data.put("message", "检查已提交，任务执行中");
        return ApiResponse.success(data, "检查已提交");
    }

    /**
     * 执行质量检查（别名端点，兼容前端 qualityService.check() 的调用路径）
     */
    @PostMapping("/check")
    public ApiResponse<Map<String, Object>> check(@RequestBody @Valid QualityCheckRunRequest request) {
        return runQualityCheck(request);
    }

    // ==================== 质量统计报表（供驾驶舱消费） ====================

    /**
     * 获取质量统计报表（V3.0.3 新增）。
     *
     * <p>供质量驾驶舱页面调用，返回问题汇总、类型分布、严重程度分布、最近检查信息、周趋势。</p>
     *
     * <h3>返回值</h3>
     * <pre>
     * {
     *   "summary": { "open": 15, "fixed": 120, "ignored": 5, "total": 140 },
     *   "byType": [{ "type": "MISSING_FK", "text": "缺少外键", "count": 45 }],
     *   "bySeverity": [{ "severity": "HIGH", "count": 10 }],
     *   "byRule": [{ "ruleName": "FK检查", "count": 45 }],
     *   "lastCheck": { "taskId": 123, "time": "2026-07-22 10:30", "issuesFound": 15, "status": "COMPLETED" },
     *   "trend": [{ "week": "2026-W29", "newIssues": 8 }]
     * }
     * </pre>
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getStats() {
        return ApiResponse.success(qualityIssueService.getQualityStats());
    }

    // ==================== 检查任务历史（供驾驶舱消费） ====================

    /**
     * 【兼容端点】旧版前端调用 /quality/issues/history?limit=20。
     * 直接代理到 check-tasks 接口，确保旧代码不报错。
     */
    @GetMapping("/history")
    public ApiResponse<List<Map<String, Object>>> getCheckHistory(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return getCheckTasks(pageNum, pageSize);
    }

    /**
     * 获取质量检查任务历史列表（V3.0.3 新增）。
     *
     * <p>供质量驾驶舱"检查任务历史"表格调用。</p>
     */
    @GetMapping("/check-tasks")
    public ApiResponse<List<Map<String, Object>>> getCheckTasks(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> result = qualityCheckTaskService.getTaskList(null, pageNum, pageSize);
        @SuppressWarnings("unchecked")
        List<QualityCheckTask> list = (List<QualityCheckTask>) result.get("data");
        int total = result.get("total") instanceof Number ? ((Number) result.get("total")).intValue() : 0;

        // 转为 Map 列表确保前端兼容
        List<Map<String, Object>> tasks = new ArrayList<>();
        if (list != null) {
            for (QualityCheckTask t : list) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", t.getId());
                m.put("taskName", t.getTaskName());
                m.put("scopeType", t.getScopeType());
                m.put("checkMode", t.getCheckMode());
                m.put("status", t.getStatus());
                m.put("issuesFound", t.getIssuesFound());
                m.put("totalRules", t.getTotalRules());
                m.put("completedRules", t.getCompletedRules());
                m.put("operator", t.getOperator());
                m.put("startTime", t.getStartTime());
                m.put("endTime", t.getEndTime());
                m.put("createTime", t.getCreateTime());
                tasks.add(m);
            }
        }
        return ApiResponse.page(tasks, total, pageNum, pageSize);
    }

    /**
     * 获取单个检查任务状态（V3.1 新增：异步检查提交后前端轮询用）。
     *
     * <p>GET /api/form/quality/issues/check-tasks/{id}</p>
     */
    @GetMapping("/check-tasks/{id}")
    public ApiResponse<QualityCheckTask> getCheckTask(@PathVariable Long id) {
        QualityCheckTask task = qualityCheckTaskService.getTaskById(id);
        if (task == null) {
            return ApiResponse.fail("检查任务不存在: " + id);
        }
        return ApiResponse.success(task);
    }

    /**
     * 终止检查任务（P1-7 新增）。
     *
     * <p>POST /api/form/quality/issues/check-tasks/{id}/cancel</p>
     * <p>终止为<b>规则粒度</b>：检查引擎在每条规则执行前检查终止标记，
     * 命中则停止后续规则并放弃本次已收集问题的落库，因此可能有秒级延迟。</p>
     *
     * @param id 任务 ID
     * @return 操作结果
     */
    @PostMapping("/check-tasks/{id}/cancel")
    public ApiResponse<?> cancelCheckTask(@PathVariable Long id) {
        QualityCheckTask task = qualityCheckTaskService.getTaskById(id);
        if (task == null) {
            return ApiResponse.fail("检查任务不存在: " + id);
        }
        if (!"RUNNING".equals(task.getStatus())) {
            return ApiResponse.fail("任务当前状态为 " + task.getStatus() + "，仅运行中的任务可终止");
        }
        qualityCheckTaskService.requestCancel(id);
        return ApiResponse.success(true, "已请求终止，任务将在当前规则执行完成后停止");
    }
}
