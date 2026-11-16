package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.AlertRule;
import avicit.form.datagovernance.service.IAlertRuleService;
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

import java.util.Map;

/**
 * 预警规则配置控制器
 * 提供预警规则的增删改查和测试接口
 *
 * <p>继承 {@link BaseController}，通用 CRUD 通过 IService 提供；
 * 规则测试为自定义业务端点。</p>
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
@RestController
@RequestMapping("/api/form/alert-rules")
public class AlertRuleController extends BaseController<IAlertRuleService, AlertRule> {

    @Autowired
    private IAlertRuleService alertRuleService;

    /**
     * 注入 Service 并绑定到父类
     */
    @Autowired
    public void configure() {
        setService(this.alertRuleService);
    }

    /**
     * 预警规则列表（分页）
     */
    @GetMapping
    public ApiResponse<PageResult<AlertRule>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return successPage(service.page(pageNum, pageSize));
    }

    /**
     * 创建预警规则
     */
    @PostMapping
    public ApiResponse<AlertRule> create(@RequestBody AlertRule entity) {
        if (service.save(entity)) {
            return success(service.getById(entity.getId()));
        }
        return fail("创建失败");
    }

    /**
     * 更新预警规则
     */
    @PutMapping("/{id}")
    public ApiResponse<AlertRule> update(
            @PathVariable Long id, @RequestBody AlertRule entity) {
        entity.setId(id);
        if (service.updateById(entity)) {
            return success(service.getById(id));
        }
        return fail("规则不存在");
    }

    /**
     * 删除预警规则
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> delete(@PathVariable Long id) {
        if (service.removeById(id)) {
            return success("规则已删除");
        }
        return fail("规则不存在");
    }

    /**
     * 测试预警规则
     */
    @PostMapping("/{id}/test")
    public ApiResponse<Map<String, Object>> test(@PathVariable Long id) {
        Map<String, Object> data = service.test(id);
        if (data != null) {
            return success(data);
        }
        return fail("规则不存在");
    }
}
