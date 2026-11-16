package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiAlertEvent;
import avicit.form.chatbi.entity.ChatBiAlertRule;
import avicit.form.chatbi.service.ChatBiAlertService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/** 阈值告警规则与事件。 */
@RestController("chatBiAlertController")
@RequestMapping("/api/form/chatbi-alert")
public class ChatBiAlertController {

    private final ChatBiAlertService alertService;

    public ChatBiAlertController(ChatBiAlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiAlertRule>> list(HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(alertService.listRules(user.getUserId()));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping
    public ApiResponse<ChatBiAlertRule> save(@RequestBody ChatBiAlertRule rule, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(alertService.save(rule, user), "已保存");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            alertService.delete(id, user);
            return ApiResponse.success("已删除");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/events")
    public ApiResponse<List<ChatBiAlertEvent>> events(
            @RequestParam(defaultValue = "50") int limit, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(alertService.recentEvents(user.getUserId(), limit));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
