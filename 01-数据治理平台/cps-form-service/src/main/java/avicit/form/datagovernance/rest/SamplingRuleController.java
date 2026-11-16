package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.SamplingRuleCreateRequest;
import avicit.form.datagovernance.dto.SamplingRuleUpdateRequest;
import avicit.form.datagovernance.entity.SamplingRule;
import avicit.form.datagovernance.service.RelationDiscoveryService;
import avicit.form.datagovernance.service.SamplingRuleService;
import avicit.form.datagovernance.service.ScheduledSamplingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/form/sampling")
public class SamplingRuleController {

    private static final Logger log = LoggerFactory.getLogger(SamplingRuleController.class);

    @Autowired
    private RelationDiscoveryService relationDiscoveryService;

    @Autowired
    private SamplingRuleService samplingRuleService;

    @Autowired
    private ScheduledSamplingService scheduledSamplingService;

    @GetMapping("/logs")
    public ApiResponse<List<Map<String, Object>>> getLogs() {
        return ApiResponse.success(relationDiscoveryService.getSamplingLogList());
    }

    @GetMapping("/rules")
    public ApiResponse<List<SamplingRule>> listRules() {
        return ApiResponse.success(samplingRuleService.getAllRules());
    }

    @PostMapping("/rules")
    public ApiResponse<?> createRule(@RequestBody @Valid SamplingRuleCreateRequest request) {
        SamplingRule entity = samplingRuleService.createRule(request);
        return ApiResponse.success(entity.getId(), "OK");
    }

    @PutMapping("/rules/{id}")
    public ApiResponse<?> updateRule(@PathVariable Long id, @RequestBody @Valid SamplingRuleUpdateRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        samplingRuleService.updateRule(id, request);
        return ApiResponse.success(true);
    }

    @DeleteMapping("/rules/{id}")
    public ApiResponse<?> deleteRule(@PathVariable Long id) {
        samplingRuleService.deleteRule(id);
        return ApiResponse.success(true);
    }

    @PostMapping("/rules/{id}/execute")
    public ApiResponse<?> executeRule(@PathVariable Long id) {
        SamplingRule rule = samplingRuleService.getRuleById(id);
        if (rule == null) {
            return ApiResponse.fail("抽样规则不存在");
        }
        scheduledSamplingService.executeSamplingRule(rule);
        return ApiResponse.success(true, "抽样规则执行完成");
    }
}
