package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiOverviewService;
import avicit.form.chatbi.service.ChatBiOpsAlertService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 平台概览聚合。 */
@RestController("chatBiOverviewController")
@RequestMapping("/api/form/chatbi-overview")
public class ChatBiOverviewController {

    private final ChatBiOverviewService overviewService;
    private final ChatBiOpsAlertService opsAlertService;

    public ChatBiOverviewController(ChatBiOverviewService overviewService,
                                    ChatBiOpsAlertService opsAlertService) {
        this.overviewService = overviewService;
        this.opsAlertService = opsAlertService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> overview(HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(overviewService.overview(user));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/alerts")
    public ApiResponse<Map<String, Object>> alerts(HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(overviewService.alerts(user));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/alerts/{code}/ack")
    public ApiResponse<Void> ack(@PathVariable String code, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            opsAlertService.ack(code, user.getUserId());
            return ApiResponse.success("已确认");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/alerts/{code}/silence")
    public ApiResponse<Void> silence(@PathVariable String code,
                                     @RequestBody(required = false) Map<String, Object> body,
                                     HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            int minutes = 60;
            if (body != null && body.get("minutes") != null) {
                try {
                    minutes = Integer.parseInt(String.valueOf(body.get("minutes")));
                } catch (Exception ignored) {
                    minutes = 60;
                }
            }
            opsAlertService.silence(code, minutes, user.getUserId());
            return ApiResponse.success("已静默");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
