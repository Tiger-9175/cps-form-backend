package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.QualityRuleCloneRequest;
import avicit.form.datagovernance.converter.QualityRuleConverter;
import avicit.form.datagovernance.dto.QualityRuleCreateRequest;
import avicit.form.datagovernance.dto.QualityRuleUpdateRequest;
import avicit.form.datagovernance.entity.QualityRule;
import avicit.form.datagovernance.service.IQualityRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 质量规则管理 Controller
 *
 * <p><b>迁移说明（P3-4）</b>：createRule/updateRule/cloneRule 入参由 Map 替换为
 * {@link QualityRuleCreateRequest}/{@link QualityRuleUpdateRequest}/{@link QualityRuleCloneRequest}，
 * 添加 @Valid 校验。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form/quality/rules")
public class QualityRuleController {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(QualityRuleController.class);

    @Autowired
    private IQualityRuleService qualityRuleService;

    @Autowired
    private QualityRuleConverter qualityRuleConverter;

    @GetMapping
    public ApiResponse<List<QualityRule>> listRules() {
        return ApiResponse.success(qualityRuleService.findAllRules());
    }

    /**
     * 标准派生质量规则（2026-08-31 P0 建设）：从数据元基座自动派生完整性/格式/值域三类规则。
     *
     * <p>GET /api/form/quality/rules/derived
     * 返回 [{ruleId, ruleName, ruleCategory, ruleType, elementId, elementName, logicDesc, severity}]</p>
     */
    @GetMapping("/derived")
    public ApiResponse<List<Map<String, Object>>> getDerivedRules() {
        return ApiResponse.success(qualityRuleService.deriveRulesFromDataElements());
    }

    /**
     * P0-2 标准驱动质量规则：按「数据元 → 表.字段」锚点批量生成**可执行**规则并落库。
     *
     * <p>POST /api/form/quality/rules/generate-from-elements
     * 请求体：{ "tableName": "MDS_ITEM", "dryRun": false }（两参数均可省略）</p>
     *
     * <p>与 GET /derived 的区别：/derived 只返回预览（不落库、不定位字段），
     * 本端点会写入 DG_QUALITY_CHECK_RULE，带上 TABLE_FILTER / COLUMN_PATTERN，
     * 并以 SOURCE_TYPE='DERIVED' + SOURCE_REF_ID=数据元ID 标记来源，可幂等重跑。</p>
     *
     * @param body tableName（可选）/ dryRun（可选，true=仅预览）
     * @return { dryRun, generated, skipped, failed, items[] }
     */
    /**
     * 规则覆盖率看板（P0-2 度量出口）。
     *
     * <p>GET /api/form/quality/rules/coverage</p>
     *
     * <p>返回两个必须分开看的比率：
     * <b>coverageRate</b>（已有规则 / 可生成锚点）反映规则是否跟上数据元；
     * <b>definitionRate</b>（可生成锚点 / 全部锚点）反映数据元定义是否完整。</p>
     *
     * @return { anchorTotal, generatable, covered, uncovered, undefinable,
     *           coverageRate, definitionRate, byType[], byTable[], gaps[] }
     */
    @GetMapping("/coverage")
    public ApiResponse<Map<String, Object>> getCoverage() {
        try {
            return ApiResponse.success(qualityRuleService.getRuleCoverage());
        } catch (Exception e) {
            log.error("[P0-2] 覆盖率看板查询失败: {}", e.getMessage(), e);
            return ApiResponse.fail("覆盖率查询失败：" + e.getMessage());
        }
    }

    @PostMapping("/generate-from-elements")
    public ApiResponse<Map<String, Object>> generateFromElements(@RequestBody(required = false) Map<String, Object> body) {
        String tableName = null;
        boolean dryRun = false;
        if (body != null) {
            Object tn = body.get("tableName");
            if (tn != null) {
                String s = String.valueOf(tn).trim();
                tableName = s.isEmpty() ? null : s;
            }
            Object d = body.get("dryRun");
            if (d != null) {
                dryRun = "true".equalsIgnoreCase(String.valueOf(d)) || Boolean.TRUE.equals(d);
            }
        }
        try {
            return ApiResponse.success(qualityRuleService.generateRulesFromElements(tableName, dryRun));
        } catch (Exception e) {
            log.error("[P0-2] 标准驱动规则生成失败: {}", e.getMessage(), e);
            return ApiResponse.fail("规则生成失败：" + e.getMessage());
        }
    }

    /**
     * 【兼容端点】旧版前端调用 /quality/rules/top?limit=20 获取规则 TOP 20。
     * 返回规则列表（按启用状态排序），供质量驾驶舱消费。
     */
    @GetMapping("/top")
    public ApiResponse<List<Map<String, Object>>> getTopRules() {
        List<QualityRule> rules = qualityRuleService.findAllRules();
        List<Map<String, Object>> list = new ArrayList<>();
        if (rules != null) {
            for (QualityRule r : rules) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("ruleName", r.getRuleName());
                m.put("ruleType", r.getRuleType());
                m.put("severity", r.getSeverity());
                m.put("enabled", r.getEnabled());
                m.put("count", 0); // 旧版前端期望 count 字段
                list.add(m);
            }
        }
        return ApiResponse.success(list);
    }

    /**
     * 创建质量规则
     * <p>P3-4：入参由 Map 替换为 {@link QualityRuleCreateRequest}，添加 @Valid 校验</p>
     */
    @PostMapping
    public ApiResponse<?> createRule(@RequestBody @Valid QualityRuleCreateRequest request) {
        QualityRule existing = qualityRuleService.findByRuleName(request.getRuleName());
        if (existing != null) {
            return ApiResponse.fail("规则名称\"" + request.getRuleName() + "\"已存在，请勿重复添加");
        }
        QualityRule rule = qualityRuleConverter.toEntity(request);
        if (rule.getSeverity() == null) {
            rule.setSeverity("MEDIUM");
        }
        if (rule.getEnabled() == null) {
            rule.setEnabled("1");
        }
        qualityRuleService.insertRule(rule);
        return ApiResponse.success(rule.getId(), "OK");
    }

    /**
     * 更新质量规则
     * <p>P3-4：入参由 Map 替换为 {@link QualityRuleUpdateRequest}，添加 @Valid 校验</p>
     */
    @PutMapping("/{id}")
    public ApiResponse<?> updateRule(@PathVariable Long id, @RequestBody @Valid QualityRuleUpdateRequest request) {
        String newRuleName = request.getRuleName();
        if (newRuleName != null && !newRuleName.trim().isEmpty()) {
            QualityRule existing = qualityRuleService.findByRuleName(newRuleName);
            if (existing != null && !existing.getId().equals(id)) {
                return ApiResponse.fail("规则名称\"" + newRuleName + "\"已存在，请勿重复使用");
            }
        }
        QualityRule rule = new QualityRule();
        rule.setId(id);
        qualityRuleConverter.updateEntity(request, rule);
        if (rule.getEnabled() == null) {
            rule.setEnabled("1");
        }
        qualityRuleService.updateRule(rule);
        return ApiResponse.success(true);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteRule(@PathVariable Long id) {
        qualityRuleService.deleteRule(id);
        return ApiResponse.success(true);
    }

    /**
     * 切换规则启用/禁用状态（V3.1 新增，供前端 CheckRulesPanel.toggleRule 使用）
     *
     * <p>PUT /api/form/quality/rules/{id}/toggle
     * body 可选：{"enabled": 0|1}，缺省时自动翻转当前状态。</p>
     *
     * <p>说明：不能复用 PUT /{id}（QualityRuleUpdateRequest.ruleName 为 @NotNull），
     * 因此单独提供 toggle 端点，仅更新 enabled 字段。</p>
     */
    @PutMapping("/{id}/toggle")
    public ApiResponse<?> toggleRule(@PathVariable Long id,
                                     @RequestBody(required = false) Map<String, Object> body) {
        List<QualityRule> all = qualityRuleService.findAllRules();
        QualityRule rule = null;
        if (all != null) {
            for (QualityRule r : all) {
                if (r.getId() != null && r.getId().equals(id)) {
                    rule = r;
                    break;
                }
            }
        }
        if (rule == null) {
            return ApiResponse.fail("规则不存在: " + id);
        }
        Object enabledObj = body != null ? body.get("enabled") : null;
        int newEnabled;
        if (enabledObj != null) {
            try {
                newEnabled = Integer.parseInt(enabledObj.toString());
            } catch (NumberFormatException e) {
                return ApiResponse.fail("enabled 参数格式错误: " + enabledObj);
            }
        } else {
            newEnabled = "1".equals(rule.getEnabled()) ? 0 : 1;
        }
        rule.setEnabled(String.valueOf(newEnabled));
        qualityRuleService.updateRule(rule);
        return ApiResponse.success(true, newEnabled == 1 ? "已启用" : "已禁用");
    }

    /**
     * 克隆规则（复制已有规则作为模板，只需修改差异化内容）
     * <p>P3-4：入参由 Map 替换为 {@link QualityRuleCloneRequest}，添加 @Valid 校验</p>
     */
    @PostMapping("/{id}/clone")
    public ApiResponse<?> cloneRule(@PathVariable Long id, @RequestBody @Valid QualityRuleCloneRequest request) {
        qualityRuleService.cloneRule(id, request.getNewRuleName());
        return ApiResponse.success(true);
    }

    /**
     * 【S1】配置一致性校验：把两类「静默失效」显式暴露。
     *
     * <p>GET /api/form/quality/rules/consistency</p>
     * <ul>
     *   <li>{@code declaredNoRule}：监控条目 CHECK_ITEMS 声明了，但规则表无该类型 → 永不执行</li>
     *   <li>{@code enabledNoDeclared}：规则已启用，但无任何条目声明 → 按「没配就不查」也不执行</li>
     * </ul>
     */
    @GetMapping("/consistency")
    public ApiResponse<Map<String, Object>> checkConsistency() {
        return ApiResponse.success(qualityRuleService.checkConfigConsistency());
    }
}
