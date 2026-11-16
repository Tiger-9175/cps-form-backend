package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiShareService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;

/** 结果快照分享。 */
@RestController("chatBiShareController")
@RequestMapping("/api/form/chatbi-share")
public class ChatBiShareController {

    private final ChatBiShareService shareService;

    public ChatBiShareController(ChatBiShareService shareService) {
        this.shareService = shareService;
    }

    @PostMapping("/message/{messageId}")
    public ApiResponse<Map<String, Object>> create(@PathVariable Long messageId,
                                                    HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            String token = shareService.create(messageId, user);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("token", token);
            data.put("path", "/cbshare?token=" + token);
            return ApiResponse.success(data, "分享链接已生成");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    /** 只读快照，凭 token 访问，不需要登录。 */
    @GetMapping("/{token}")
    public ApiResponse<Map<String, Object>> snapshot(@PathVariable String token) {
        try {
            return ApiResponse.success(shareService.snapshot(token));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
