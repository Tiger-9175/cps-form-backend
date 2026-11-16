package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiLearningService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** P2 未命中治理入口。 */
@RestController("chatBiLearningController")
@RequestMapping("/api/form/chatbi-learning")
public class ChatBiLearningController {

    private final ChatBiLearningService service;

    public ChatBiLearningController(ChatBiLearningService service) {
        this.service = service;
    }

    @GetMapping("/unmatched")
    public ApiResponse<List<Map<String, Object>>> unmatched(
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(defaultValue = "50") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.unmatched(days, limit));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/alias")
    public ApiResponse<Void> addAlias(@RequestBody Map<String, String> body,
                                      HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            service.addAlias(body.get("metricCode"), body.get("alias"), user.getUserId());
            return ApiResponse.success("别名已添加");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
