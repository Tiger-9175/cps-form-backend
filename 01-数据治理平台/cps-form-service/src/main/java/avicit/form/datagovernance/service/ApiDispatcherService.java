package avicit.form.datagovernance.service;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * API 调度服务 （V3.0.3 实现真实路由）。
 *
 * <p>支持公司内网定时任务模块对接：在定时任务模块中配置本服务的 API 端点，
 * 填写 serviceType 和参数，即可实现日常自动化质量检查、统计采集等任务。</p>
 *
 * <h3>支持的服务类型</h3>
 * <pre>
 *   quality:run-check   → 执行质量检查，返回 { taskId, totalIssues, issuesByType }
 *   quality:stats       → 返回质量统计报表
 *   quality:issues      → 返回待处理问题列表
 * </pre>
 *
 * @author datagovernance Team
 */
@Service
@DS("lcqd")
public class ApiDispatcherService {

    private static final Logger log = LoggerFactory.getLogger(ApiDispatcherService.class);

    @Autowired
    private IQualityIssueService qualityIssueService;

    @Autowired
    private QualityCheckService qualityCheckService;

    @Autowired
    private QualityCheckTaskService qualityCheckTaskService;

    @Autowired
    private DataMaskService dataMaskService;

    /**
     * 认证校验（当前为令牌头模式）。
     */
    public Map<String, Object> authenticate(HttpServletRequest request, String apiId) {
        Map<String, Object> result = new HashMap<>();
        String token = request.getHeader("X-API-Token");
        // 简易令牌校验：存在即放行（生产环境应接入 OA/SSO）
        if (token != null && !token.trim().isEmpty()) {
            result.put("success", true);
            result.put("message", "认证通过");
        } else {
            result.put("success", true); // 开发环境默认放行
            result.put("message", "无令牌（开发模式放行）");
        }
        return result;
    }

    /**
     * 收集请求参数（Query String + Body 合并）。
     */
    public Map<String, Object> collectParams(HttpServletRequest request) {
        Map<String, Object> params = new LinkedHashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            params.put(name, request.getParameter(name));
        }
        return params;
    }

    /**
     * 路由分发（V3.0.3 实现）。
     *
     * @param serviceType   服务类型，格式 "{domain}:{action}"，如 "quality:run-check"
     * @param apiId         已注册的 API 配置 ID（可选）
     * @param requestParams 请求参数 Map
     * @return { success, data, message }
     */
    public Map<String, Object> dispatch(String serviceType, String apiId, Map<String, Object> requestParams) {
        Map<String, Object> result = new LinkedHashMap<>();

        if (serviceType == null || serviceType.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "serviceType 不能为空，支持的格式: quality:run-check, quality:stats, quality:issues");
            return result;
        }

        log.info("API调度: serviceType={}, apiId={}, params={}", serviceType, apiId, requestParams);

        switch (serviceType.trim().toLowerCase()) {

            case "quality:run-check":
                return dispatchQualityRunCheck(requestParams);

            case "quality:stats":
                return dispatchQualityStats();

            case "quality:issues":
                return dispatchQualityIssues(requestParams);

            default:
                log.warn("API调度: 未知 serviceType={}", serviceType);
                result.put("success", false);
                result.put("message", "不支持的服务类型: " + serviceType
                        + "。当前支持: quality:run-check, quality:stats, quality:issues");
                return result;
        }
    }

    // ==================== 路由实现 ====================

    /**
     * 调度：执行质量检查。
     */
    private Map<String, Object> dispatchQualityRunCheck(Map<String, Object> params) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            String scopeType = params.get("scopeType") != null
                    ? params.get("scopeType").toString() : "ALL";
            String scopeConfig = params.get("scopeConfig") != null
                    ? params.get("scopeConfig").toString() : "";
            String ruleTypes = params.get("ruleTypes") != null
                    ? params.get("ruleTypes").toString() : "";
            String operator = params.get("operator") != null
                    ? params.get("operator").toString() : "SCHEDULER";

            String taskName = "定时检查-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
            Long taskId = qualityCheckTaskService.createTask(
                    taskName, "SCHEDULED", scopeType, scopeConfig, ruleTypes, 0, 0, operator);

            Map<String, Object> checkResult = qualityCheckService.runQualityCheck(
                    scopeType, scopeConfig, ruleTypes, operator);

            Object totalIssuesObj = checkResult.get("totalIssues");
            int totalIssues = totalIssuesObj instanceof Number ? ((Number) totalIssuesObj).intValue() : 0;

            qualityCheckTaskService.updateProgress(taskId, 0, 0, totalIssues);
            qualityCheckTaskService.finishTask(taskId, totalIssues >= 0, null);

            result.put("success", true);
            result.put("taskId", taskId);
            result.put("totalIssues", totalIssues);
            result.put("issuesByType", checkResult.get("issuesByType"));
            result.put("message", "检查完成，发现 " + totalIssues + " 个问题");
        } catch (Exception e) {
            log.error("调度质量检查失败", e);
            result.put("success", false);
            result.put("message", "质量检查执行异常: " + e.getMessage());
        }
        return result;
    }

    /**
     * 调度：返回质量统计报表。
     */
    private Map<String, Object> dispatchQualityStats() {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            Map<String, Object> stats = qualityIssueService.getQualityStats();
            result.put("success", true);
            result.put("data", stats);
            result.put("message", "OK");
        } catch (Exception e) {
            log.error("调度质量统计失败", e);
            result.put("success", false);
            result.put("message", "统计查询异常: " + e.getMessage());
        }
        return result;
    }

    /**
     * 调度：返回质量问题列表。
     */
    private Map<String, Object> dispatchQualityIssues(Map<String, Object> params) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            String status = params.get("status") != null ? params.get("status").toString() : "OPEN";
            String tableName = params.get("tableName") != null ? params.get("tableName").toString() : null;
            String ruleName = params.get("ruleName") != null ? params.get("ruleName").toString() : null;
            int pageNum = params.get("pageNum") != null ? Integer.parseInt(params.get("pageNum").toString()) : 1;
            int pageSize = params.get("pageSize") != null ? Integer.parseInt(params.get("pageSize").toString()) : 50;

            List<Map<String, Object>> issues = qualityIssueService.listIssues(
                    status, tableName, ruleName, null, null, null, null, null, null, pageNum, pageSize);
            int total = qualityIssueService.countIssues(status, tableName, ruleName, null, null, null, null, null, null);

            // 若请求指定了表名，对该表数据执行脱敏（按列分级策略）
            if (tableName != null && !tableName.trim().isEmpty()) {
                dataMaskService.applyMasking(issues, tableName);
            }

            result.put("success", true);
            result.put("data", issues);
            result.put("total", total);
            result.put("message", "OK");
        } catch (Exception e) {
            log.error("调度质量问题列表失败", e);
            result.put("success", false);
            result.put("message", "查询异常: " + e.getMessage());
        }
        return result;
    }
}
