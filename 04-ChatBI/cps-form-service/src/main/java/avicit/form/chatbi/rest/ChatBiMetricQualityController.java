package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiMetricQualityService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 指标血缘与质量。 */
@RestController("chatBiMetricQualityController")
@RequestMapping("/api/form/chatbi-metric-quality")
public class ChatBiMetricQualityController {

    private final ChatBiMetricQualityService service;

    public ChatBiMetricQualityController(ChatBiMetricQualityService service) {
        this.service = service;
    }

    @GetMapping("/{metricName}")
    public ApiResponse<Map<String, Object>> quality(@PathVariable String metricName,
                                                     HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.quality(metricName));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/{metricName}/lineage")
    public ApiResponse<Map<String, Object>> lineage(@PathVariable String metricName,
                                                     HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.lineage(metricName));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/{metricName}/check")
    public ApiResponse<Map<String, Object>> check(@PathVariable String metricName,
                                                   HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.check(metricName, user), "检查完成");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/summary")
    public ApiResponse<List<Map<String, Object>>> summary(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.summary());
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
