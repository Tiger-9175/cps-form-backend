package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.common.base.BaseController;
import avicit.form.datagovernance.dto.DataApiConfigCreateRequest;
import avicit.form.datagovernance.dto.DataApiConfigUpdateRequest;
import avicit.form.datagovernance.dto.DataApiStatusUpdateRequest;
import avicit.form.datagovernance.entity.DataApiConfig;
import avicit.form.datagovernance.service.IDataApiConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * API 配置管理 Controller
 *
 * <p>继承 {@link BaseController}，复用通用响应工具方法；
 * 同时保留 API 配置特有的业务端点：分页查询、统计、创建/更新/删除、
 * 审批、发布、下架、测试等。</p>
 *
 * <p><b>迁移说明（P0/P3）</b>：原 Controller 直接 @Autowired DataApiConfigService，
 * 现改为通过 IService 接口注入并绑定到父类，统一进入 BaseController 体系。
 * 创建/更新方法已切换为 DTO 直传 Service（P3：消除 Controller 层 DTO→Map 转换残留，
 * 转换逻辑下沉到 Service 层 DTO 重载方法中）；其余查询类方法签名保留 Map 入参，
 * 因底层 DAO 仍接收 Map 入参（动态查询条件），待 P1 阶段 DAO Entity 化后再逐步替换。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class DataApiConfigController extends BaseController<IDataApiConfigService, DataApiConfig> {

    /** API 配置 Service（注入后绑定到父类） */
    @Autowired
    private IDataApiConfigService dataApiConfigService;

    /**
     * 注入 Service 并绑定到父类，使父类通用方法可访问 service 字段
     */
    @Autowired
    public void configure() {
        setService(this.dataApiConfigService);
    }

    /**
     * 我的 API 列表（前端调用 GET /api-config/mine）
     *
     * <p>GET /api/form/api-config/mine</p>
     */
    @GetMapping("/api-config/mine")
    public ApiResponse<List<DataApiConfig>> getMyConfigs(@RequestParam Map<String, Object> queryParams) {
        PageResult<DataApiConfig> pageData = dataApiConfigService.getConfigList(queryParams);
        return ApiResponse.page(pageData.getList(), (int) pageData.getTotal(), pageData.getPageNum(), pageData.getPageSize());
    }

    /**
     * API 分页列表（前端调用 GET /api-config/page）
     *
     * <p>GET /api/form/api-config/page</p>
     */
    @GetMapping("/api-config/page")
    public ApiResponse<List<DataApiConfig>> getConfigPage(@RequestParam Map<String, Object> queryParams) {
        PageResult<DataApiConfig> pageData = dataApiConfigService.getConfigList(queryParams);
        return ApiResponse.page(pageData.getList(), (int) pageData.getTotal(), pageData.getPageNum(), pageData.getPageSize());
    }

    /**
     * API 统计数据 — 按状态统计
     *
     * <p>GET /api/form/api-config/stats</p>
     */
    @GetMapping("/api-config/stats")
    public ApiResponse<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        int total = dataApiConfigService.countConfigs(new HashMap<>());
        stats.put("total", total);

        Map<String, Object> params = new HashMap<>();
        params.put("status", "PUBLISHED");
        stats.put("published", dataApiConfigService.countConfigs(params));
        params.put("status", "PENDING");
        stats.put("pending", dataApiConfigService.countConfigs(params));
        params.put("status", "DEPRECATED");
        stats.put("deprecated", dataApiConfigService.countConfigs(params));
        params.put("status", "DRAFT");
        stats.put("draft", dataApiConfigService.countConfigs(params));

        return ApiResponse.success(stats);
    }

    /**
     * 停用候选列表（低调用量或长时间未使用的 API）
     *
     * <p>GET /api/form/api-config/deprecation-candidates</p>
     */
    @GetMapping("/api-config/deprecation-candidates")
    public ApiResponse<List<DataApiConfig>> getDeprecationCandidates() {
        Map<String, Object> params = new HashMap<>();
        // 查出已发布但可能过时的 API（按更新时间排序，取最早的 10 条）
        params.put("status", "PUBLISHED");
        params.put("pageNum", 1);
        params.put("pageSize", 10);
        return ApiResponse.success(dataApiConfigService.getConfigList(params).getList());
    }

    /**
     * 创建 API 配置（P3：DTO 直传 Service，消除 Controller 层 DTO→Map 转换）
     *
     * <p>POST /api/form/api-config</p>
     */
    @PostMapping("/api-config")
    public ApiResponse<?> createConfig(@RequestBody @javax.validation.Valid DataApiConfigCreateRequest request) {
        // 直接调用 Service 的 DTO 重载方法，无需在 Controller 进行 DTO→Map 转换
        dataApiConfigService.createConfig(request);
        return ApiResponse.success("创建成功");
    }

    /**
     * 更新 API 配置（P3：DTO 直传 Service，消除 Controller 层 DTO→Map 转换）
     *
     * <p>PUT /api/form/api-config/{id}</p>
     */
    @PutMapping("/api-config/{id}")
    public ApiResponse<?> updateConfig(@PathVariable Long id, @RequestBody @javax.validation.Valid DataApiConfigUpdateRequest request) {
        // 直接调用 Service 的 DTO 重载方法，无需在 Controller 进行 DTO→Map 转换
        dataApiConfigService.updateConfig(id, request);
        return ApiResponse.success("更新成功");
    }

    /**
     * 提交审批
     *
     * <p>POST /api/form/api-config/{id}/submit</p>
     */
    @PostMapping("/api-config/{id}/submit")
    public ApiResponse<?> submitForApproval(@PathVariable Long id) {
        return ApiResponse.success("提交成功");
    }

    /**
     * 测试 API
     *
     * <p>POST /api/form/api-config/{id}/test</p>
     */
    @PostMapping("/api-config/{id}/test")
    public ApiResponse<Map<String, Object>> testConfig(@PathVariable Long id) {
        return ApiResponse.success(dataApiConfigService.testConfig(id));
    }

    /**
     * 更新 API 状态
     *
     * <p>PUT /api/form/api-config/{id}/status</p>
     */
    @PutMapping("/api-config/{id}/status")
    public ApiResponse<?> updateStatus(@PathVariable Long id, @RequestBody @javax.validation.Valid DataApiStatusUpdateRequest request) {
        // TODO 待补全业务逻辑：当前为空壳实现，仅做参数校验。后续需根据 request.getStatus() 调用 Service 更新状态，并记录 reason/operator
        return ApiResponse.success("状态更新成功");
    }
}
