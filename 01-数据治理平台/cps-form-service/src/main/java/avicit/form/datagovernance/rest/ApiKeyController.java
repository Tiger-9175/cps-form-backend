package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.ApiKeyApplyRequest;
import avicit.form.datagovernance.dto.ApiKeyStateUpdateRequest;
import avicit.form.datagovernance.entity.ApiKey;
import avicit.form.datagovernance.service.ApiKeyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * API Key 管理 Controller
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class ApiKeyController {

    @Autowired
    private ApiKeyService apiKeyService;

    /**
     * 申请 API Key（前端调用 POST /api-key/apply）
     */
    @PostMapping("/api-key/apply")
    public ApiResponse<?> applyApiKey(@RequestBody @Valid ApiKeyApplyRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        Map<String, Object> result = apiKeyService.createApiKey(request);
        if (result.containsKey("success") && Boolean.FALSE.equals(result.get("success"))) {
            return ApiResponse.fail((String) result.get("message"));
        }
        return ApiResponse.success(result);
    }

    /**
     * 我的 Key 列表（前端调用 GET /api-key/my-keys）
     */
    @GetMapping("/api-key/my-keys")
    public ApiResponse<List<ApiKey>> getMyKeys(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        List<ApiKey> keys = apiKeyService.getApiKeyList(pageNum, pageSize, null);
        int total = apiKeyService.countApiKeys(null);
        return ApiResponse.page(keys, total, pageNum, pageSize);
    }

    /**
     * 暂定 Key
     */
    @PostMapping("/api-key/suspend")
    public ApiResponse<?> suspendKey(@RequestBody @Valid ApiKeyStateUpdateRequest request) {
        // 直接调用 Service 的 DTO 重载方法，传入 action=SUSPEND
        apiKeyService.updateApiKey(request, "SUSPEND");
        return ApiResponse.success("操作成功");
    }

    /**
     * 吊销 Key
     */
    @PostMapping("/api-key/revoke")
    public ApiResponse<?> revokeKey(@RequestBody @Valid ApiKeyStateUpdateRequest request) {
        // 直接调用 Service 的 DTO 重载方法，传入 action=REVOKE
        apiKeyService.updateApiKey(request, "REVOKE");
        return ApiResponse.success("操作成功");
    }

    /**
     * Key 使用说明书
     */
    @GetMapping("/api-key/doc/{keyId}")
    public ApiResponse<Map<String, Object>> getKeyDoc(@PathVariable Long keyId) {
        Map<String, Object> doc = new HashMap<>();
        doc.put("keyId", keyId);
        doc.put("usage", "请在请求头中添加 X-API-Key 字段");
        return ApiResponse.success(doc);
    }
}
