package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.ProfileMetricCreateRequest;
import avicit.form.datagovernance.dto.ProfileMetricStatusUpdateRequest;
import avicit.form.datagovernance.dto.ProfileMetricUpdateRequest;
import avicit.form.datagovernance.entity.ProfileMetricDef;
import avicit.form.datagovernance.service.ProfileMetricService;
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

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.List;

/**
 * 画像指标管理 Controller
 *
 * <p>功能描述：提供数据画像指标的增删改查及状态切换接口，供前端 ProfileMetricView 使用。</p>
 *
 * <p>接口列表：</p>
 * <ul>
 *   <li>GET    /list            - 查询指定表的分析指标</li>
 *   <li>POST   /                - 新增画像指标</li>
 *   <li>PUT    /{id}            - 更新画像指标</li>
 *   <li>DELETE /{id}            - 删除画像指标</li>
 *   <li>PUT    /{id}/status     - 更新指标启用/禁用状态</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-24
 */
@RestController
@RequestMapping("/api/form/profile-metrics")
public class ProfileMetricController {

    @Autowired
    private ProfileMetricService profileMetricService;

    /**
     * 分页查询画像指标定义列表
     *
     * @param metricType 指标类型（可选）
     * @param enabled    是否启用（可选，null 表示全部）
     * @param pageNum    页码
     * @param pageSize   每页条数
     * @return 指标定义分页列表
     */
    @GetMapping("/list")
    public ApiResponse<List<ProfileMetricDef>> list(
            @RequestParam(required = false) String metricType,
            @RequestParam(required = false) Integer enabled,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        List<ProfileMetricDef> all = profileMetricService.listMetrics(metricType, enabled);
        int total = all.size();
        int from = (pageNum - 1) * pageSize;
        int to = Math.min(from + pageSize, total);
        List<ProfileMetricDef> page = from >= total
                ? new ArrayList<>()
                : new ArrayList<>(all.subList(from, to));
        return ApiResponse.page(page, total, pageNum, pageSize);
    }

    /**
     * 新增画像指标
     *
     * <p>对应前端 profileMetricService.create(data) → POST /profile-metrics/</p>
     *
     * <p>入参由 Map 替换为 {@link ProfileMetricCreateRequest}，添加 @Valid 校验。</p>
     *
     * @param request 指标参数
     * @return 操作结果
     */
    @PostMapping("")
    public ApiResponse<Void> create(@RequestBody @Valid ProfileMetricCreateRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        profileMetricService.addMetric(request);
        return ApiResponse.success(null);
    }

    /**
     * 更新画像指标
     *
     * <p>对应前端 profileMetricService.update(id, data) → PUT /profile-metrics/{id}</p>
     *
     * <p>入参由 Map 替换为 {@link ProfileMetricUpdateRequest}，添加 @Valid 校验。</p>
     *
     * @param id      指标ID
     * @param request 指标参数
     * @return 操作结果
     */
    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable("id") Long id, @RequestBody @Valid ProfileMetricUpdateRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        profileMetricService.updateMetric(id, request);
        return ApiResponse.success(null);
    }

    /**
     * 删除画像指标
     *
     * <p>对应前端 profileMetricService.delete(id) → DELETE /profile-metrics/{id}</p>
     *
     * @param id 指标ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        profileMetricService.deleteMetric(id);
        return ApiResponse.success(null);
    }

    /**
     * 更新指标启用/禁用状态
     *
     * <p>对应前端 profileMetricService.updateStatus(id, status) → PUT /profile-metrics/{id}/status</p>
     *
     * <p>入参由 Map 替换为 {@link ProfileMetricStatusUpdateRequest}，添加 @Valid 校验。</p>
     *
     * @param id      指标ID
     * @param request 请求体 { status: 1|0 }
     * @return 操作结果
     */
    @PutMapping("/{id}/status")
    public ApiResponse<Void> updateStatus(@PathVariable("id") Long id, @RequestBody @Valid ProfileMetricStatusUpdateRequest request) {
        Integer status = request.getStatus();
        profileMetricService.updateStatus(id, status);
        return ApiResponse.success(null);
    }
}
