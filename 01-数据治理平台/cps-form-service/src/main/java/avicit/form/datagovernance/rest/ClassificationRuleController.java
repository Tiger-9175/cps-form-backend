package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.ClassificationRule;
import avicit.form.datagovernance.service.IClassificationRuleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 识别规则控制器 (CLASSIFICATION_RULE)
 * 管理数据分类分级的识别规则，支持启用/禁用
 *
 * <p>继承 {@link BaseController}，通过 {@link #service} 字段调用业务层。</p>
 *
 * @author datagovernance Team
 */
@RestController
@RequestMapping("/api/form/classification-rule")
public class ClassificationRuleController
        extends BaseController<IClassificationRuleService, ClassificationRule> {

    /** 注入识别规则 Service（用于绑定到父类及业务方法调用） */
    @Autowired
    private IClassificationRuleService classificationRuleService;

    /**
     * 注入 Service 并绑定到父类，使父类通用方法可访问 service 字段
     */
    @Autowired
    public void configure() {
        setService(this.classificationRuleService);
    }

    /** 查询所有规则 */
    @GetMapping
    public ApiResponse<List<ClassificationRule>> list() {
        return ApiResponse.success(service.findAll());
    }

    /** 查询已启用的规则 */
    @GetMapping("/enabled")
    public ApiResponse<List<ClassificationRule>> listEnabled() {
        return ApiResponse.success(service.findAllEnabled());
    }

    /** 根据ID查询规则 */
    @GetMapping("/{id}")
    public ApiResponse<ClassificationRule> getById(@PathVariable Long id) {
        ClassificationRule rule = service.findById(id);
        if (rule == null) {
            return ApiResponse.fail("规则不存在：" + id);
        }
        return ApiResponse.success(rule);
    }

    /** 新增规则 */
    @PostMapping
    public ApiResponse<?> create(@RequestBody ClassificationRule rule) {
        // 唯一性校验
        ClassificationRule existing = service.findByName(rule.getRuleName());
        if (existing != null) {
            return ApiResponse.fail("规则名称已存在：" + rule.getRuleName());
        }
        service.insert(rule);
        return ApiResponse.success("新增成功");
    }

    /** 更新规则 */
    @PutMapping("/{id}")
    public ApiResponse<?> update(@PathVariable Long id, @RequestBody ClassificationRule rule) {
        rule.setId(id);
        service.update(rule);
        return ApiResponse.success("更新成功");
    }

    /** 删除规则 */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        service.delete(id);
        return ApiResponse.success("删除成功");
    }

    /** 切换启用/禁用 */
    @PutMapping("/{id}/toggle")
    public ApiResponse<?> toggle(@PathVariable Long id) {
        service.toggleEnabled(id);
        return ApiResponse.success("切换成功");
    }
}
