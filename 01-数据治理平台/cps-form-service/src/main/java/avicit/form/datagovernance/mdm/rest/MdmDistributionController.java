package avicit.form.datagovernance.mdm.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.mdm.entity.MdmDistributionConfig;
import avicit.form.datagovernance.mdm.entity.MdmDistributionLog;
import avicit.form.datagovernance.mdm.service.MdmDistributionService;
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
import java.util.Map;

/**
 * MDM 分发管理 Controller
 *
 * <p>路由前缀：/api/form/mdm
 * 覆盖：分发配置 CRUD 与连接测试、分发日志查询与重试</p>
 *
 * @since 2026-08-07
 */
@RestController
@RequestMapping("/api/form/mdm")
public class MdmDistributionController {

    private static final Logger log = LoggerFactory.getLogger(MdmDistributionController.class);

    @Autowired
    private MdmDistributionService distributionService;

    // ==================== 分发配置 ====================

    @GetMapping("/dist-configs")
    public ApiResponse<?> listConfigs(@RequestParam(required = false) Long domainId) {
        try {
            List<MdmDistributionConfig> list = distributionService.listConfigsByDomain(domainId);
            return ApiResponse.success(list);
        } catch (Exception e) {
            log.error("查询分发配置列表失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/dist-configs")
    public ApiResponse<?> createConfig(@RequestBody MdmDistributionConfig config) {
        try {
            distributionService.createConfig(config);
            return ApiResponse.success(config, "创建成功");
        } catch (Exception e) {
            log.error("创建分发配置失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PutMapping("/dist-configs/{id}")
    public ApiResponse<?> updateConfig(@PathVariable Long id, @RequestBody MdmDistributionConfig config) {
        try {
            config.setId(id);
            distributionService.updateConfig(config);
            return ApiResponse.success(config, "更新成功");
        } catch (Exception e) {
            log.error("更新分发配置失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @DeleteMapping("/dist-configs/{id}")
    public ApiResponse<?> deleteConfig(@PathVariable Long id) {
        try {
            distributionService.deleteConfig(id);
            return ApiResponse.success(null, "删除成功");
        } catch (Exception e) {
            log.error("删除分发配置失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/dist-configs/{id}/test")
    public ApiResponse<?> testConnection(@PathVariable Long id) {
        try {
            Map<String, Object> result = distributionService.testConnection(id);
            return ApiResponse.success(result);
        } catch (Exception e) {
            log.error("测试分发连接失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    // ==================== 分发日志 ====================

    @GetMapping("/dist-logs")
    public ApiResponse<?> listDistLogs(@RequestParam(required = false) Long configId,
                                        @RequestParam(required = false) Long recordId) {
        try {
            List<MdmDistributionLog> list = distributionService.listDistLogs(configId, recordId);
            return ApiResponse.success(list);
        } catch (Exception e) {
            log.error("查询分发日志失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }

    @PostMapping("/dist-logs/{id}/retry")
    public ApiResponse<?> retryDistLog(@PathVariable Long id) {
        try {
            distributionService.retryDistLog(id);
            return ApiResponse.success(null, "重发成功");
        } catch (Exception e) {
            log.error("重发失败", e);
            return ApiResponse.fail(e.getMessage());
        }
    }
}
