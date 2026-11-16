package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.entity.DataMaskPolicy;
import avicit.form.datagovernance.service.DataMaskPolicyService;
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

/**
 * 数据脱敏策略 REST API
 * <p>数据管理员在管理端配置各等级数据的脱敏规则。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
@RestController
@RequestMapping("/api/form/data-mask-policy")
public class DataMaskPolicyController {

    private static final Logger log = LoggerFactory.getLogger(DataMaskPolicyController.class);

    @Autowired
    private DataMaskPolicyService dataMaskPolicyService;

    /** 查询所有策略 */
    @GetMapping
    public ApiResponse<java.util.List<DataMaskPolicy>> listAll() {
        return ApiResponse.success(dataMaskPolicyService.findAll());
    }

    /** 根据ID查询 */
    @GetMapping("/{id}")
    public ApiResponse<DataMaskPolicy> getById(@PathVariable Long id) {
        DataMaskPolicy policy = dataMaskPolicyService.findById(id);
        if (policy == null) {
            return ApiResponse.fail("策略不存在");
        }
        return ApiResponse.success(policy);
    }

    /** 新增策略 */
    @PostMapping
    public ApiResponse<Void> create(@RequestBody DataMaskPolicy policy) {
        log.info("新增脱敏策略: policyName={}, gradeCode={}", policy.getPolicyName(), policy.getGradeCode());
        dataMaskPolicyService.insert(policy);
        return ApiResponse.success("策略已创建");
    }

    /** 更新策略 */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @RequestBody DataMaskPolicy policy) {
        policy.setId(id);
        dataMaskPolicyService.update(policy);
        return ApiResponse.success("策略已更新");
    }

    /** 删除策略 */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dataMaskPolicyService.delete(id);
        return ApiResponse.success("策略已删除");
    }
}
