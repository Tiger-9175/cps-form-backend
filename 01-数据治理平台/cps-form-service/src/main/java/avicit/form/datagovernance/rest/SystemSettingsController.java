package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.SystemConfigUpdateRequest;
import avicit.form.datagovernance.dto.SystemEntriesUpdateRequest;
import avicit.form.datagovernance.dto.SystemScheduleUpdateRequest;
import avicit.form.datagovernance.service.SystemSettingsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统设置控制器
 * 提供调度管理、系统配置、入口管理接口
 *
 * <p><b>迁移说明（P4-2）</b>：所有 @RequestBody Map 入参替换为强类型 DTO，
 * 添加 @Valid 校验注解，Service 层已新增 DTO 重载方法，Controller 直接透传 DTO。</p>
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
@RestController
@RequestMapping("/api/form/system")
public class SystemSettingsController {

    @Autowired
    private SystemSettingsService systemSettingsService;

    /**
     * 获取调度任务列表
     */
    @GetMapping("/schedules")
    public ApiResponse<Map<String, Object>> getSchedules() {
        Map<String, Object> data = systemSettingsService.getSchedules();
        return ApiResponse.success(data);
    }

    /**
     * 启停调度
     */
    @PutMapping("/schedules/{jobName}")
    public ApiResponse<Map<String, Object>> updateSchedule(
            @PathVariable String jobName, @RequestBody @Valid SystemScheduleUpdateRequest request) {
        boolean enabled = Boolean.TRUE.equals(request.getEnabled());
        Map<String, Object> data = systemSettingsService.updateSchedule(jobName, enabled);
        if (data != null) {
            return ApiResponse.success(data);
        }
        return ApiResponse.fail("调度任务不存在");
    }

    /**
     * 手动触发调度
     */
    @PostMapping("/schedules/{jobName}/trigger")
    public ApiResponse<Map<String, Object>> triggerJob(@PathVariable String jobName) {
        Map<String, Object> data = systemSettingsService.triggerJob(jobName);
        if (data != null) {
            return ApiResponse.success(data);
        }
        return ApiResponse.fail("调度任务不存在");
    }

    /**
     * 获取系统配置
     */
    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> getConfig() {
        Map<String, Object> data = systemSettingsService.getConfig();
        return ApiResponse.success(data);
    }

    /**
     * 更新系统配置
     */
    @PutMapping("/config")
    public ApiResponse<Map<String, Object>> updateConfig(@RequestBody @Valid SystemConfigUpdateRequest request) {
        Map<String, Object> data = systemSettingsService.updateConfig(request);
        if (data != null) {
            return ApiResponse.success(data);
        }
        return ApiResponse.fail("配置项不存在");
    }

    /**
     * 获取入口配置
     */
    @GetMapping("/entries")
    public ApiResponse<Map<String, Object>> getEntries() {
        Map<String, Object> data = systemSettingsService.getEntries();
        return ApiResponse.success(data);
    }

    /**
     * 更新入口配置
     */
    @PutMapping("/entries")
    public ApiResponse<Map<String, Object>> updateEntries(@RequestBody @Valid SystemEntriesUpdateRequest request) {
        Map<String, Object> data = systemSettingsService.updateEntries(request);
        return ApiResponse.success(data);
    }
}
