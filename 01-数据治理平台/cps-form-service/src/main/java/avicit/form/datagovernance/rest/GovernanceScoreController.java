package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.ImprovementUpdateRequest;
import avicit.form.datagovernance.dto.ImprovementVO;
import avicit.form.datagovernance.dto.OrgTreeNodeVO;
import avicit.form.datagovernance.dto.ScoreSummaryVO;
import avicit.form.datagovernance.service.IGovernanceScoreService;
import avicit.form.datagovernance.service.IImprovementService;
import avicit.form.datagovernance.service.IOrgRefService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 治理评分看板控制器（V3.6.0）
 * <p>
 * 提供11个REST端点：总览、排名、趋势、维度明细、计算、改进建议CRUD、组织树、
 * 权重配置、智能诊断。
 * 评分数据可通过定时调度自动计算（GovernanceScoreScheduler），也支持手动触发。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.5.0
 */
@RestController
@RequestMapping("/api/form/governance-score")
public class GovernanceScoreController {

    private static final Logger log = LoggerFactory.getLogger(GovernanceScoreController.class);

    @Autowired
    private IGovernanceScoreService scoreService;
    @Autowired
    private IImprovementService improvementService;
    @Autowired
    private IOrgRefService orgRefService;

    /**
     * 1. 获取治理评分总览
     */
    @GetMapping("/summary")
    public ApiResponse<?> getSummary(
            @RequestParam(required = false) String orgCode,
            @RequestParam(required = false) String orgLevel) {

        ScoreSummaryVO summary = scoreService.getSummary(orgCode, orgLevel);
        if (summary == null) {
            return ApiResponse.fail("尚未生成评分数据，请先执行评分计算");
        }
        return ApiResponse.success(summary);
    }

    /**
     * 2. 组织排名（支持多级钻取）
     */
    @GetMapping("/ranking")
    public ApiResponse<?> getRanking(
            @RequestParam(defaultValue = "DEPT") String orgLevel,
            @RequestParam(required = false) String parentOrgCode) {

        Map<String, Object> result = scoreService.getRanking(orgLevel, parentOrgCode);
        return ApiResponse.success(result);
    }

    /**
     * 3. 评分趋势
     */
    @GetMapping("/trend")
    public ApiResponse<?> getTrend(
            @RequestParam(required = false) String orgCode,
            @RequestParam(required = false) String orgLevel,
            @RequestParam(defaultValue = "WEEKLY") String period,
            @RequestParam(defaultValue = "8") int weeks) {

        String effectiveOrgCode = orgCode != null ? orgCode : "";
        String effectiveOrgLevel = orgLevel != null ? orgLevel : "GLOBAL";

        Map<String, Object> result = scoreService.getTrend(effectiveOrgCode, effectiveOrgLevel, period, weeks);
        return ApiResponse.success(result);
    }

    /**
     * 4. 维度明细
     */
    @GetMapping("/dimension-detail")
    public ApiResponse<?> getDimensionDetail(@RequestParam Long snapshotId) {
        return ApiResponse.success(scoreService.getDimensionDetail(snapshotId));
    }

    /**
     * 5. 手动触发评分计算
     */
    @PostMapping("/calculate")
    public ApiResponse<?> triggerCalculate(
            @RequestParam(required = false) String orgType,
            @RequestParam(defaultValue = "MANUAL") String snapshotType) {

        log.info("手动触发评分计算: orgType={}, snapshotType={}", orgType, snapshotType);
        ScoreSummaryVO result = scoreService.calculate(orgType, snapshotType);
        return ApiResponse.success(result, "评分计算完成");
    }

    /**
     * 6. 获取改进建议列表
     */
    @GetMapping("/improvements")
    public ApiResponse<?> getImprovements(
            @RequestParam(required = false) String orgCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String dimCode) {

        List<ImprovementVO> list = improvementService.getImprovements(orgCode, status, dimCode);
        return ApiResponse.success(list);
    }

    /**
     * 7. 更新改进建议
     */
    @PutMapping("/improvements/{id}")
    public ApiResponse<?> updateImprovement(
            @PathVariable Long id,
            @RequestBody @Valid ImprovementUpdateRequest request) {

        // 直接调用 Service 的 DTO 重载方法
        improvementService.updateImprovement(id, request);
        return ApiResponse.success("更新成功");
    }

    /**
     * 8. 获取组织树（用于前端级联选择）
     */
    @GetMapping("/org-tree")
    public ApiResponse<?> getOrgTree() {
        List<OrgTreeNodeVO> tree = orgRefService.buildOrgTree();
        return ApiResponse.success(Collections.singletonMap("orgTree", tree));
    }

    // ==================== [Phase3] 权重配置 ====================

    /**
     * 9. 获取当前权重配置
     */
    @GetMapping("/weight-config")
    public ApiResponse<?> getWeightConfig() {
        Map<String, Integer> weights = scoreService.getWeightConfig();
        Map<String, Object> result = new HashMap<>();
        result.put("weights", weights);
        result.put("totalWeight", weights.values().stream().mapToInt(Integer::intValue).sum());
        return ApiResponse.success(result);
    }

    /**
     * 10. 更新权重配置（仅允许调整现有维度权重百分占比）
     */
    @PutMapping("/weight-config")
    public ApiResponse<?> updateWeightConfig(@RequestBody Map<String, Integer> weights) {
        if (weights == null || weights.isEmpty()) {
            return ApiResponse.fail("权重配置不能为空");
        }
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        if (total != 100) {
            return ApiResponse.fail("权重总和必须为100，当前=" + total);
        }
        scoreService.updateWeightConfig(weights);
        return ApiResponse.success(weights, "权重配置更新成功");
    }

    // ==================== [Phase3] 智能诊断 ====================

    /**
     * 11. 治理智能诊断 — 对比当前与历史快照，识别降分维度和改进方向。
     */
    @GetMapping("/diagnose")
    public ApiResponse<?> diagnose(
            @RequestParam(required = false) String orgCode,
            @RequestParam(required = false) String orgLevel) {
        Map<String, Object> result = scoreService.diagnose(orgCode, orgLevel);
        return ApiResponse.success(result);
    }

    // ==================== [Phase4] 归因分析 ====================

    /**
     * 12. 归因分析 — 指定维度深钻到表和字段级根因。
     */
    @GetMapping("/root-cause")
    public ApiResponse<?> getRootCause(
            @RequestParam(required = false) String orgCode,
            @RequestParam String dimCode,
            @RequestParam(required = false) String orgLevel) {
        Map<String, Object> result = scoreService.getRootCause(orgCode, orgLevel, dimCode);
        return ApiResponse.success(result);
    }
}
