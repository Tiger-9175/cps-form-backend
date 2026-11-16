package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.QualityMonitorScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 质量监控范围-受控库清单管理 Controller
 *
 * <p>提供纳入质量监控的库（schema）清单的查询与维护能力。该清单是各 Mapper
 * 中 owner 过滤条件的唯一取值来源，新增库只需在此登记一次，
 * 元数据工作台、质量检查、治理评分、血缘构建等模块同步生效。</p>
 *
 * <p>角色约定：查看类接口面向所有登录用户；确认纳管/排除属于治理决策，
 * 由管理员操作（操作人取自请求头 X-User-Id，用于留痕）。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
@RestController
@RequestMapping("/api/form/monitor-scope")
public class MonitorScopeController {

    @Autowired
    private QualityMonitorScopeService qualityMonitorScopeService;

    /**
     * 查询受控清单。
     *
     * @param status 状态筛选（DISCOVERED/ENABLED/DISABLED），为空表示全部
     * @return 清单列表
     */
    @GetMapping("/list")
    public ApiResponse<List<Map<String, Object>>> listScopes(
            @RequestParam(value = "status", required = false) String status) {
        return ApiResponse.success(qualityMonitorScopeService.listScopes(status));
    }

    /**
     * 查询当前已启用的 owner 清单。
     *
     * @return 已启用的 owner 名称列表
     */
    @GetMapping("/enabled")
    public ApiResponse<List<String>> getEnabledScopes() {
        return ApiResponse.success(qualityMonitorScopeService.getEnabledScopeNames());
    }

    /**
     * 自动发现候选库并登记为"待确认"。
     *
     * <p>扫描当前实例中尚未登记的业务 schema；仅登记不启用，
     * 需管理员确认后才纳入监控范围。</p>
     *
     * @return 发现结果：discoveredCount、candidates
     */
    @PostMapping("/discover")
    public ApiResponse<Map<String, Object>> discoverCandidates() {
        return ApiResponse.success(qualityMonitorScopeService.discoverCandidates(), "发现完成");
    }

    /**
     * 确认纳入监控范围。
     *
     * @param id       清单项主键
     * @param operator 操作人（请求头 X-User-Id）
     * @param remark   备注，可为空
     * @return 操作结果
     */
    @PostMapping("/{id}/confirm")
    public ApiResponse<?> confirmScope(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String operator,
            @RequestParam(value = "remark", required = false) String remark) {
        qualityMonitorScopeService.confirmScope(id, operator, remark);
        return ApiResponse.success("已纳入监控范围");
    }

    /**
     * 排除监控范围。
     *
     * @param id       清单项主键
     * @param operator 操作人（请求头 X-User-Id）
     * @param remark   备注，可为空
     * @return 操作结果
     */
    @PostMapping("/{id}/disable")
    public ApiResponse<?> disableScope(
            @PathVariable("id") Long id,
            @RequestHeader(value = "X-User-Id", defaultValue = "SYSTEM") String operator,
            @RequestParam(value = "remark", required = false) String remark) {
        qualityMonitorScopeService.disableScope(id, operator, remark);
        return ApiResponse.success("已排除该库");
    }

    /**
     * 刷新清单项的对象数。
     *
     * @param id 清单项主键
     * @return 刷新后的对象数
     */
    @PostMapping("/{id}/refresh")
    public ApiResponse<Integer> refreshTableCount(@PathVariable("id") Long id) {
        return ApiResponse.success(qualityMonitorScopeService.refreshTableCount(id), "已刷新");
    }
}
