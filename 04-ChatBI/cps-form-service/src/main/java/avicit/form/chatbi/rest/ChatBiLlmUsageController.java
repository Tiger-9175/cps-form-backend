package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiLlmUsageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 大模型用量统计。 */
@RestController("chatBiLlmUsageController")
@RequestMapping("/api/form/chatbi-llm-usage")
public class ChatBiLlmUsageController {

    private final ChatBiLlmUsageService usageService;

    public ChatBiLlmUsageController(ChatBiLlmUsageService usageService) {
        this.usageService = usageService;
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats(
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(defaultValue = "30") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(usageService.stats(user.getUserId(), days, limit));
        } catch (Exception e) {
            String msg = e.getMessage();
            return ApiResponse.fail(msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg);
        }
    }
}
