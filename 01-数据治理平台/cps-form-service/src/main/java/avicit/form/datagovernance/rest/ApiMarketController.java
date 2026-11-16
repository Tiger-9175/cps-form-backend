package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.ApiMarketService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * API 市场 Controller
 *
 * @author datagovernance Team
 * @since 2026-07-21
 */
@RestController
@RequestMapping("/api/form")
public class ApiMarketController {

    @Autowired
    private ApiMarketService apiMarketService;

    /**
     * 分页查询 API 市场列表（前端调用 GET /api-market/list）
     */
    @GetMapping("/api-market/list")
    public ApiResponse<List<Map<String, Object>>> getApiList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        List<Map<String, Object>> apis = apiMarketService.getApiList(pageNum, pageSize, keyword, status);
        int total = apiMarketService.countApis(keyword, status);
        return ApiResponse.page(apis, total, pageNum, pageSize);
    }

    /**
     * 获取 API 详情（前端调用 GET /api-market/detail/{id}）
     */
    @GetMapping("/api-market/detail/{id}")
    public ApiResponse<Map<String, Object>> getApiDetail(@PathVariable Long id) {
        return ApiResponse.success(apiMarketService.getApiDetail(id));
    }

    /**
     * 发布 API
     */
    @PostMapping("/api-market/publish/{id}")
    public ApiResponse<?> publishApi(@PathVariable Long id) {
        apiMarketService.publishApi(id);
        return ApiResponse.success("发布成功");
    }

    /**
     * 下架 API
     */
    @PostMapping("/api-market/offline/{id}")
    public ApiResponse<?> offlineApi(@PathVariable Long id) {
        apiMarketService.offlineApi(id);
        return ApiResponse.success("下架成功");
    }
}
