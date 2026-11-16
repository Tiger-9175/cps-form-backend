package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiBoardShareService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/** 看板只读分享。 */
@RestController("chatBiBoardShareController")
@RequestMapping("/api/form/chatbi-board-share")
public class ChatBiBoardShareController {

    private final ChatBiBoardShareService service;

    public ChatBiBoardShareController(ChatBiBoardShareService service) {
        this.service = service;
    }

    @PostMapping("/board/{boardId}")
    public ApiResponse<Map<String, Object>> create(@PathVariable Long boardId,
                                                   HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            String token = service.create(user, boardId);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("token", token);
            data.put("path", "/cbboard-share?token=" + token);
            return ApiResponse.success(data, "看板分享链接已生成");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/{token}")
    public ApiResponse<Map<String, Object>> snapshot(@PathVariable String token) {
        try {
            return ApiResponse.success(service.snapshot(token));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
