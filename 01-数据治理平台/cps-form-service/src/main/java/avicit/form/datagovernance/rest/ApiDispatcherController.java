package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.service.ApiDispatcherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * 统一 API 调度控制器
 *
 * <p>接收外部 RESTful 调用，根据路径参数动态路由到对应的数据服务。
 * 路由规则：/api/dispatch/{serviceType}/{apiId}?params=...</p>
 *
 * @author datagovernance Team
 * @since 2026-07-04
 */
@RestController
@RequestMapping("/api/dispatch")
public class ApiDispatcherController {

    private static final Logger log = LoggerFactory.getLogger(ApiDispatcherController.class);

    @Autowired
    private ApiDispatcherService apiDispatcherService;

    /**
     * 通用请求转发调度（GET）
     */
    @GetMapping("/{serviceType}/{apiId}")
    public ApiResponse<?> dispatchGet(@PathVariable String serviceType,
                                       @PathVariable String apiId,
                                       HttpServletRequest request,
                                       HttpServletResponse response) {
        return dispatchRequest(serviceType, apiId, request);
    }

    /**
     * 通用请求转发调度（POST）
     */
    @PostMapping("/{serviceType}/{apiId}")
    public ApiResponse<?> dispatchPost(@PathVariable String serviceType,
                                        @PathVariable String apiId,
                                        HttpServletRequest request) {
        return dispatchRequest(serviceType, apiId, request);
    }

    /**
     * 通用请求转发调度（PUT）
     */
    @PutMapping("/{serviceType}/{apiId}")
    public ApiResponse<?> dispatchPut(@PathVariable String serviceType,
                                       @PathVariable String apiId,
                                       HttpServletRequest request) {
        return dispatchRequest(serviceType, apiId, request);
    }

    /**
     * 通用请求转发调度（DELETE）
     */
    @DeleteMapping("/{serviceType}/{apiId}")
    public ApiResponse<?> dispatchDelete(@PathVariable String serviceType,
                                          @PathVariable String apiId,
                                          HttpServletRequest request) {
        return dispatchRequest(serviceType, apiId, request);
    }

    /**
     * 动态 API 调度（兼容旧格式 /api/dispatch/{apiId}）
     */
    @RequestMapping("/{apiId}")
    public ApiResponse<?> dispatchLegacy(@PathVariable String apiId,
                                          HttpServletRequest request) {
        return dispatchRequest("default", apiId, request);
    }

    // ==================== 核心调度逻辑 ====================

    private ApiResponse<?> dispatchRequest(String serviceType, String apiId, HttpServletRequest request) {
        // 权限校验
        Map<String, Object> authResult = apiDispatcherService.authenticate(request, apiId);
        if (authResult != null && Boolean.FALSE.equals(authResult.get("success"))) {
            return ApiResponse.fail((String) authResult.get("message"));
        }

        // 请求参数收集
        Map<String, Object> requestParams = apiDispatcherService.collectParams(request);

        // 执行调度：根据 serviceType 和 apiId 路由并执行
        Map<String, Object> dispatchResult = apiDispatcherService.dispatch(serviceType, apiId, requestParams);

        if (dispatchResult == null) {
            return ApiResponse.fail("未找到对应的数据服务");
        }

        return ApiResponse.of(
                !Boolean.FALSE.equals(dispatchResult.get("success")),
                dispatchResult.get("data"),
                (String) dispatchResult.get("message"));
    }
}
