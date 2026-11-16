package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiSubscription;
import avicit.form.chatbi.service.ChatBiSubscriptionService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 问数订阅。 */
@RestController("chatBiSubscriptionController")
@RequestMapping("/api/form/chatbi-subscription")
public class ChatBiSubscriptionController {

    private final ChatBiSubscriptionService service;

    public ChatBiSubscriptionController(ChatBiSubscriptionService service) {
        this.service = service;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiSubscription>> list(HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.list(user.getUserId()));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping
    public ApiResponse<ChatBiSubscription> save(@RequestBody ChatBiSubscription item,
                                                 HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.save(item, user), "已订阅");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PutMapping("/{id}/enabled")
    public ApiResponse<Void> setEnabled(@PathVariable Long id,
                                        @RequestBody Map<String, Object> body,
                                        HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            Object value = body == null ? null : body.get("enabled");
            boolean enabled = value instanceof Boolean ? (Boolean) value
                    : value != null && ("Y".equalsIgnoreCase(String.valueOf(value))
                    || "true".equalsIgnoreCase(String.valueOf(value)));
            service.setEnabled(id, enabled, user.getUserId());
            return ApiResponse.success("已更新");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            service.delete(id, user.getUserId());
            return ApiResponse.success("已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/{id}/run")
    public ApiResponse<ChatBiSubscription> run(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.runNow(id, user), "已执行");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
