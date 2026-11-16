package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.QualityFixOrder;
import avicit.form.datagovernance.entity.QualityFixScript;
import avicit.form.datagovernance.entity.QualityIssueLog;
import avicit.form.datagovernance.entity.QualityOwnerDeptMap;
import avicit.form.datagovernance.service.QualityFixService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 整改闭环 Controller（P2）
 *
 * <p>覆盖「四级整改」的 L0/L1/L2 与闭环复检：</p>
 * <ul>
 *   <li><b>L0 自动定级</b>：{@code POST /auto-triage}——只改治理平台自身字段</li>
 *   <li><b>L1 脚本</b>：生成 → 审批 → 执行（自动执行仅限 CREATE INDEX 白名单）</li>
 *   <li><b>L2 工单</b>：派发 → 反馈 → 复检闭环</li>
 *   <li><b>责任人映射</b>：库(owner) → 部门/责任人（派单兜底）</li>
 * </ul>
 *
 * <p>操作人取自请求头 {@code X-User-Id}，用于留痕（写入 QUALITY_ISSUE_LOG）。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@RestController
@RequestMapping("/api/form/quality-fix")
public class QualityFixController {

    /** 整改闭环服务 */
    @Autowired
    private QualityFixService qualityFixService;

    // ==================== 概览 ====================

    /**
     * 整改闭环概览（脚本与工单的分状态统计、超期数）。
     *
     * <p>GET /api/form/quality-fix/overview</p>
     */
    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.success(qualityFixService.getOverview());
    }

    // ==================== 责任人映射 ====================

    /**
     * 查询库责任映射清单。
     *
     * <p>GET /api/form/quality-fix/owner-map?enabledOnly=true</p>
     */
    @GetMapping("/owner-map")
    public ApiResponse<List<QualityOwnerDeptMap>> listOwnerDeptMaps(
            @RequestParam(value = "enabledOnly", defaultValue = "false") boolean enabledOnly) {
        return ApiResponse.success(qualityFixService.listOwnerDeptMaps(enabledOnly));
    }

    /**
     * 更新库责任映射（部门/责任人/联系方式）。
     *
     * <p>PUT /api/form/quality-fix/owner-map/{id}</p>
     */
    @PutMapping("/owner-map/{id}")
    public ApiResponse<?> saveOwnerDeptMap(
            @PathVariable("id") Long id,
            @RequestBody QualityOwnerDeptMap body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        body.setId(id);
        qualityFixService.saveOwnerDeptMap(body, defaultOperator(operator));
        return ApiResponse.success(true, "已保存");
    }

    // ==================== L0 自动定级 ====================

    /**
     * L0 自动整改：对 OPEN 问题族自动定级（回填责任人 + 推进至已定级）。
     *
     * <p>POST /api/form/quality-fix/auto-triage</p>
     * <p>只更新治理平台自身字段，不触碰业务库数据，全部动作写入流转日志。</p>
     */
    @PostMapping("/auto-triage")
    public ApiResponse<Map<String, Object>> autoTriage(
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        return ApiResponse.success(qualityFixService.autoTriage(defaultOperator(operator)));
    }

    // ==================== L1 脚本 ====================

    /**
     * 按问题生成整改脚本（L1）。
     *
     * <p>POST /api/form/quality-fix/scripts/generate</p>
     * <p>请求体：{"issueIds": [1,2,3]}</p>
     */
    @PostMapping("/scripts/generate")
    public ApiResponse<Map<String, Object>> generateScripts(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        return ApiResponse.success(
                qualityFixService.generateScripts(parseIds(body), defaultOperator(operator)));
    }

    /**
     * 按问题族一键生成整改脚本（C2）。
     *
     * <p>POST /api/form/quality-fix/families/generate-scripts</p>
     * <p>请求体：{"familyKey": "ORPHAN_TABLE@CPS_MDS"}</p>
     * <p>族键放在请求体而非路径，避免 {@code @} 符号带来的路由歧义。</p>
     */
    @PostMapping("/families/generate-scripts")
    public ApiResponse<Map<String, Object>> generateScriptsByFamily(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        String familyKey = body.get("familyKey") == null ? null : String.valueOf(body.get("familyKey"));
        return ApiResponse.success(
                qualityFixService.generateScriptsByFamily(familyKey, defaultOperator(operator)));
    }

    /**
     * 按问题族一键派发整改工单（C2）。
     *
     * <p>POST /api/form/quality-fix/families/create-orders</p>
     * <p>请求体：{"familyKey": "...", "dueDays": 15}</p>
     */
    @PostMapping("/families/create-orders")
    public ApiResponse<Map<String, Object>> createOrdersByFamily(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        String familyKey = body.get("familyKey") == null ? null : String.valueOf(body.get("familyKey"));
        Integer dueDays = body.get("dueDays") == null ? 15
                : Integer.valueOf(String.valueOf(body.get("dueDays")));
        return ApiResponse.success(
                qualityFixService.createOrdersByFamily(familyKey, dueDays, defaultOperator(operator)));
    }

    /**
     * 分页查询整改脚本。
     *
     * <p>GET /api/form/quality-fix/scripts/page?status=&amp;scriptType=&amp;keyword=&amp;pageNum=&amp;pageSize=</p>
     */
    @GetMapping("/scripts/page")
    public ApiResponse<List<QualityFixScript>> pageScripts(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "scriptType", required = false) String scriptType,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        QualityFixScript query = new QualityFixScript();
        query.setStatus(status);
        query.setScriptType(scriptType);
        query.setKeyword(keyword);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        List<QualityFixScript> list = qualityFixService.listScripts(query);
        int total = qualityFixService.countScripts(query);
        return ApiResponse.page(list, total, pageNum, pageSize);
    }

    /**
     * 审批脚本（通过/驳回）。
     *
     * <p>PUT /api/form/quality-fix/scripts/{id}/approve</p>
     * <p>请求体：{"approved": true, "remark": "同意"}</p>
     */
    @PutMapping("/scripts/{id}/approve")
    public ApiResponse<?> approveScript(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        boolean approved = body != null && Boolean.parseBoolean(String.valueOf(body.get("approved")));
        String remark = body == null || body.get("remark") == null ? null : body.get("remark").toString();
        qualityFixService.approveScript(id, approved, remark, defaultOperator(operator));
        return ApiResponse.success(true, approved ? "已审批通过" : "已驳回");
    }

    /**
     * 执行已审批的脚本（仅 CREATE INDEX 白名单，且不含占位符）。
     *
     * <p>POST /api/form/quality-fix/scripts/{id}/execute</p>
     */
    @PostMapping("/scripts/{id}/execute")
    public ApiResponse<Map<String, Object>> executeScript(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        return ApiResponse.success(qualityFixService.executeScript(id, defaultOperator(operator)));
    }

    /**
     * 脚本 Oracle 语法预校验（C3）。
     *
     * <p>POST /api/form/quality-fix/scripts/{id}/validate</p>
     * <p>用 JDBC 把语句送数据库解析（不执行）来验证语法，供前端在审批前预览；
     * 审批（approve）与执行（execute）时后端也会各自强制校验一次。</p>
     */
    @PostMapping("/scripts/{id}/validate")
    public ApiResponse<Map<String, Object>> validateScript(@PathVariable("id") Long id) {
        return ApiResponse.success(qualityFixService.validateScript(id));
    }

    // ==================== L2 工单 ====================

    /**
     * 派发整改工单（L2）。
     *
     * <p>POST /api/form/quality-fix/orders</p>
     * <p>请求体：{"issueIds": [1,2,3], "dueDays": 15}</p>
     */
    @PostMapping("/orders")
    public ApiResponse<Map<String, Object>> createOrders(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        Integer dueDays = null;
        if (body != null && body.get("dueDays") instanceof Number) {
            dueDays = ((Number) body.get("dueDays")).intValue();
        }
        return ApiResponse.success(
                qualityFixService.createOrders(parseIds(body), dueDays, defaultOperator(operator)));
    }

    /**
     * 分页查询整改工单。
     *
     * <p>GET /api/form/quality-fix/orders/page?status=&amp;keyword=&amp;dueFilter=OVERDUE&amp;pageNum=&amp;pageSize=</p>
     */
    @GetMapping("/orders/page")
    public ApiResponse<List<QualityFixOrder>> pageOrders(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "tableOwner", required = false) String tableOwner,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "dueFilter", required = false) String dueFilter,
            @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
            @RequestParam(value = "pageSize", defaultValue = "20") int pageSize) {
        QualityFixOrder query = new QualityFixOrder();
        query.setStatus(status);
        query.setTableOwner(tableOwner);
        query.setKeyword(keyword);
        query.setDueFilter(dueFilter);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        List<QualityFixOrder> list = qualityFixService.listOrders(query);
        int total = qualityFixService.countOrders(query);
        return ApiResponse.page(list, total, pageNum, pageSize);
    }

    /**
     * 回填整改反馈（工单进入待复检）。
     *
     * <p>PUT /api/form/quality-fix/orders/{id}/feedback</p>
     * <p>请求体：{"feedback": "已补充外键约束"}</p>
     */
    @PutMapping("/orders/{id}/feedback")
    public ApiResponse<?> feedbackOrder(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        String feedback = body == null || body.get("feedback") == null ? null : body.get("feedback").toString();
        qualityFixService.feedbackOrder(id, feedback, defaultOperator(operator));
        return ApiResponse.success(true, "反馈已提交，等待复检");
    }

    /**
     * 复检工单（复用检查引擎判定问题是否仍存在）。
     *
     * <p>POST /api/form/quality-fix/orders/{id}/recheck</p>
     * <p>请求体：{"remark": "复检说明"}</p>
     */
    @PostMapping("/orders/{id}/recheck")
    public ApiResponse<Map<String, Object>> recheckOrder(
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        String remark = body == null || body.get("remark") == null ? null : body.get("remark").toString();
        return ApiResponse.success(qualityFixService.recheckOrder(id, remark, defaultOperator(operator)));
    }

    // ==================== 时间线 ====================

    /**
     * 查询问题的整改时间线（流转日志）。
     *
     * <p>GET /api/form/quality-fix/issues/{issueId}/timeline?limit=50</p>
     */
    @GetMapping("/issues/{issueId}/timeline")
    public ApiResponse<List<QualityIssueLog>> timeline(
            @PathVariable("issueId") Long issueId,
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        return ApiResponse.success(qualityFixService.getIssueTimeline(issueId, limit));
    }

    // ==================== 内部工具 ====================

    /**
     * 从请求体解析问题 ID 列表。
     *
     * @param body 请求体，形如 {"issueIds": [1,2,3]}
     * @return ID 列表（可能为空列表）
     */
    private List<Long> parseIds(Map<String, Object> body) {
        List<Long> ids = new ArrayList<Long>();
        if (body == null) {
            return ids;
        }
        Object obj = body.get("issueIds");
        if (obj instanceof List) {
            for (Object o : (List<?>) obj) {
                if (o instanceof Number) {
                    ids.add(((Number) o).longValue());
                } else if (o != null) {
                    try {
                        ids.add(Long.valueOf(o.toString()));
                    } catch (NumberFormatException ignored) {
                        // 非法 ID 直接忽略，由 Service 侧校验空列表
                    }
                }
            }
        }
        return ids;
    }

    /** 操作人兜底 */
    private String defaultOperator(String operator) {
        return (operator == null || operator.trim().isEmpty()) ? "SYSTEM" : operator.trim();
    }
}
