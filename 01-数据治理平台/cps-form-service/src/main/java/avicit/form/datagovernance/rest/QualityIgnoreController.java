package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.QualityIgnoreRuleCreateRequest;
import avicit.form.datagovernance.service.QualityIgnoreRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 质量问题忽略规则管理 Controller
 *
 * <p><b>迁移说明（P3-4）</b>：createIgnoreRule 入参由 Map 替换为
 * {@link QualityIgnoreRuleCreateRequest}，添加 @Valid 校验。
 * Service 层提供 DTO 重载方法，Controller 直接调用，无需 DTO→Map 转换。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form/quality/ignore-rule")
public class QualityIgnoreController {

    @Autowired
    private QualityIgnoreRuleService qualityIgnoreRuleService;

    /**
     * 创建忽略规则
     * <p>P3-4：入参由 Map 替换为 {@link QualityIgnoreRuleCreateRequest}，添加 @Valid 校验</p>
     */
    @PostMapping
    public ApiResponse<?> createIgnoreRule(@RequestBody @Valid QualityIgnoreRuleCreateRequest request) {
        Map<String, Object> existing = qualityIgnoreRuleService.findByCompositeKey(
                request.getTableName(), request.getColumnName(), request.getIssueType());
        // 【Bug 修复 2026-09-11】EntityConvertUtil.toMap(null) 返回的是空 Map 而非 null，
        // 原判断 `existing != null` 恒为真 → 新增忽略规则永远被误判为"已存在"而失败。
        // 改为同时判空集合。同时补充 ENABLED/UPDATE 字段与 UPDATE_TIME 记录。
        if (existing != null && !existing.isEmpty()) {
            return ApiResponse.fail("该忽略规则已存在，请勿重复添加");
        }

        // 直接调用 Service 的 DTO 重载方法，返回的 Map 含回写 ID
        // 并发下仍可能撞唯一索引 UK_QIR_KEY，转为友好提示而非 500
        try {
            Map<String, Object> body = qualityIgnoreRuleService.insertIgnoreRule(request);
            return ApiResponse.success(body.get("ID"), "OK");
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "" : e.getMessage();
            // 库中唯一索引名：UK_IGNORE_COMPOSITE（历史）+ UK_QIR_KEY（P1-8 补充）；
            // 并发场景下可能绕过上面的应用层查重，此处统一转为友好提示
            if (msg.contains("UK_IGNORE_COMPOSITE") || msg.contains("UK_QIR_KEY")
                    || msg.contains("ORA-00001") || msg.contains("违反唯一约束")) {
                return ApiResponse.fail("该忽略规则已存在，请勿重复添加");
            }
            throw e;
        }
    }

    @DeleteMapping
    public ApiResponse<?> deleteIgnoreRule(
            @RequestParam("tableName") String tableName,
            @RequestParam(value = "columnName", required = false, defaultValue = "") String columnName,
            @RequestParam("issueType") String issueType) {
        int deleted = qualityIgnoreRuleService.deleteByCompositeKey(tableName, columnName, issueType);
        if (deleted == 0) {
            return ApiResponse.fail("未找到匹配的忽略规则");
        }
        return ApiResponse.success(true);
    }

    /**
     * 查询全部忽略规则（含停用，供管理页面）。
     *
     * <p>GET /api/form/quality/ignore-rule</p>
     */
    @GetMapping
    public ApiResponse<List<Map<String, Object>>> listIgnoreRules() {
        return ApiResponse.success(qualityIgnoreRuleService.findAllIgnoreRules());
    }

    /**
     * 启用/停用忽略规则（P1-8 新增）。
     *
     * <p>PUT /api/form/quality/ignore-rule/{id}/toggle?enabled=1|0</p>
     * <p>停用后规则保留在库中，但不参与检查抑制——便于"临时关闭观察影响"。</p>
     *
     * @param id       规则 ID
     * @param enabled  1 启用 / 0 停用
     * @param operator 操作人（请求头 X-User-Id）
     * @return 操作结果
     */
    @PutMapping("/{id}/toggle")
    public ApiResponse<?> toggleIgnoreRule(
            @PathVariable("id") Long id,
            @RequestParam("enabled") Integer enabled,
            @RequestHeader(value = "X-User-Id", required = false) String operator) {
        String op = (operator == null || operator.trim().isEmpty()) ? "SYSTEM" : operator.trim();
        qualityIgnoreRuleService.updateEnabled(id, enabled, op);
        return ApiResponse.success(true, enabled == 1 ? "已启用" : "已停用");
    }

    /**
     * 按主键删除忽略规则（P1-8 新增，供管理页面使用）。
     *
     * <p>DELETE /api/form/quality/ignore-rule/{id}</p>
     *
     * @param id 规则 ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteIgnoreRuleById(@PathVariable("id") Long id) {
        qualityIgnoreRuleService.deleteById(id);
        return ApiResponse.success(true, "已删除");
    }
}
