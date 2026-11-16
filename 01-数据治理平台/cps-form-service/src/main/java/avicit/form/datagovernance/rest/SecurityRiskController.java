package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.SecurityRiskHandleRequest;
import avicit.form.datagovernance.service.SecurityRiskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 安全风险 REST 控制器
 * 提供安全风险概览、趋势分析、详情查询、处理与解决等接口
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@RestController
@RequestMapping("/api/form/security")
public class SecurityRiskController {

    @Autowired
    private SecurityRiskService securityRiskService;

    /**
     * 获取安全风险总览
     *
     * @return 高危/中危/低危数量 + 风险分布列表
     */
    @GetMapping("/risk-overview")
    public ApiResponse<Map<String, Object>> getRiskOverview() {
        Map<String, Object> result = securityRiskService.getRiskOverview();
        return ApiResponse.success(result);
    }

    /**
     * 获取风险趋势数据
     *
     * @param months 统计月数，默认6
     * @return 按月聚合的风险趋势列表
     */
    @GetMapping("/risk-trend")
    public ApiResponse<List<Map<String, Object>>> getRiskTrend(
            @RequestParam(defaultValue = "6") int months) {
        return ApiResponse.success(securityRiskService.getRiskTrend(months));
    }

    /**
     * 获取指定风险项的详情
     *
     * @param id 风险记录ID
     * @return 风险详情数据
     */
    @GetMapping("/risk-detail/{id}")
    public ApiResponse<Map<String, Object>> getRiskDetail(@PathVariable Long id) {
        Map<String, Object> detail = securityRiskService.getRiskDetail(id);
        if (detail == null) {
            return ApiResponse.fail("风险记录不存在: " + id);
        }
        return ApiResponse.success(detail);
    }

    /**
     * 处理风险：将状态更新为 IN_PROGRESS，并设置处理人
     *
     * @param id      风险记录ID
     * @param request 请求体，包含 handler 字段
     * @return 操作结果
     */
    @PutMapping("/risk-handle/{id}")
    public ApiResponse<?> handleRisk(@PathVariable Long id, @RequestBody @Valid SecurityRiskHandleRequest request) {
        // handler 未传时默认 "当前用户"
        String handler = request.getHandler() != null ? request.getHandler() : "当前用户";
        boolean ok = securityRiskService.handleRisk(id, handler);
        if (!ok) {
            return ApiResponse.fail("处理风险失败: " + id);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("status", "IN_PROGRESS");
        result.put("handler", handler);
        return ApiResponse.success(result, "风险已开始处理");
    }

    /**
     * 解决风险：将状态更新为 RESOLVED
     *
     * @param id      风险记录ID
     * @param request 请求体，包含 handler 字段
     * @return 操作结果
     */
    @PutMapping("/risk-resolve/{id}")
    public ApiResponse<?> resolveRisk(@PathVariable Long id, @RequestBody @Valid SecurityRiskHandleRequest request) {
        // handler 未传时默认 "当前用户"
        String handler = request.getHandler() != null ? request.getHandler() : "当前用户";
        boolean ok = securityRiskService.resolveRisk(id, handler);
        if (!ok) {
            return ApiResponse.fail("解决风险失败: " + id);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("id", id);
        result.put("status", "RESOLVED");
        result.put("handler", handler);
        return ApiResponse.success(result, "风险已解决");
    }

    /**
     * 手动触发从分类扫描结果同步风险
     *
     * @return 同步结果，包含新生成的风险数量
     */
    @PostMapping("/sync-risks")
    public ApiResponse<Map<String, Object>> syncRisks() {
        int count = securityRiskService.syncRisksFromScan();
        Map<String, Object> result = new HashMap<>();
        result.put("syncedCount", count);
        result.put("message", count > 0
                ? "同步完成，共生成 " + count + " 条风险"
                : "没有待同步的高等级扫描结果");
        return ApiResponse.success(result);
    }
}
