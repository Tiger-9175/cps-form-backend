package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.entity.QualityAlert;
import avicit.form.datagovernance.service.IQualityAlertService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 质量预警控制器
 * 提供质量预警列表查询、详情查看、统计分布、确认预警接口
 *
 * <p>继承 {@link BaseController}，通过 {@link #configure()} 绑定 Service，
 * 同时保留原有的预警列表、详情、统计、确认等业务端点。</p>
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
@RestController
@RequestMapping("/api/form/quality-alert")
public class QualityAlertController extends BaseController<IQualityAlertService, QualityAlert> {

    @Autowired
    private IQualityAlertService qualityAlertService;

    /**
     * 注入 Service 并绑定到父类
     */
    @Autowired
    public void configure() {
        setService(this.qualityAlertService);
    }

    /**
     * 分页获取质量预警列表
     *
     * @param type     预警类型（可选）
     * @param severity 严重程度（可选）
     * @param pageNum  页码
     * @param pageSize 每页大小
     * @return 分页预警列表
     */
    @GetMapping("/list")
    public ApiResponse<Map<String, Object>> listAlerts(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String severity,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        Map<String, Object> data = qualityAlertService.listAlerts(type, severity, pageNum, pageSize);
        return ApiResponse.success(data);
    }

    /**
     * 获取预警详情
     *
     * @param id 预警 ID
     * @return 预警详情
     */
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> getAlertDetail(@PathVariable Long id) {
        Map<String, Object> data = qualityAlertService.getAlertDetail(id);
        if (data == null) {
            return ApiResponse.fail("预警不存在");
        }
        return ApiResponse.success(data);
    }

    /**
     * 获取预警统计（按严重度和类型分布）
     *
     * @return 统计数据
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getAlertStats() {
        Map<String, Object> data = qualityAlertService.getAlertStats();
        return ApiResponse.success(data);
    }

    /**
     * 确认预警
     *
     * @param id       预警 ID
     * @param userName 确认人（通过请求参数传递）
     * @return 操作结果
     */
    @PutMapping("/{id}/acknowledge")
    public ApiResponse<String> acknowledgeAlert(
            @PathVariable Long id,
            @RequestParam(defaultValue = "admin") String userName) {
        qualityAlertService.acknowledgeAlert(id, userName);
        return ApiResponse.success("预警已确认");
    }
}
