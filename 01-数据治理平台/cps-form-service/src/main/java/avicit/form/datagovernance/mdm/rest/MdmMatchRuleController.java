package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.mdm.entity.MdmMatchRule;
import avicit.form.datagovernance.mdm.service.MdmMatchRuleService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * MDM 匹配规则管理 Controller
 *
 * <p>路由前缀：/api/form/mdm/match-rules
 * 覆盖：匹配规则 CRUD</p>
 *
 * @since 2026-08-07
 */
@RestController
@RequestMapping("/api/form/mdm/match-rules")
public class MdmMatchRuleController {

    private static final Logger log = LoggerFactory.getLogger(MdmMatchRuleController.class);

    @Autowired
    private MdmMatchRuleService matchRuleService;

    @GetMapping
    public ApiResponse<?> listRules(@RequestParam(required = false) Long domainId) {
        try {
            List<MdmMatchRule> list = matchRuleService.listRulesByDomain(domainId);
            return ApiResponse.success(list);
        } catch (Exception e) {
            log.error("查询匹配规则列表失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping
    public ApiResponse<?> createRule(@RequestBody MdmMatchRule rule) {
        try {
            matchRuleService.createRule(rule);
            return ApiResponse.success(rule, "创建成功");
        } catch (Exception e) {
            log.error("创建匹配规则失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<?> updateRule(@PathVariable Long id, @RequestBody MdmMatchRule rule) {
        try {
            rule.setId(id);
            matchRuleService.updateRule(rule);
            return ApiResponse.success(rule, "更新成功");
        } catch (Exception e) {
            log.error("更新匹配规则失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<?> deleteRule(@PathVariable Long id) {
        try {
            matchRuleService.deleteRule(id);
            return ApiResponse.success(null, "删除成功");
        } catch (Exception e) {
            log.error("删除匹配规则失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }
}
