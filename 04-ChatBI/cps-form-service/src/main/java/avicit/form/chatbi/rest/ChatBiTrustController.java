package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiTrustService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 可信覆盖度。 */
@RestController("chatBiTrustController")
@RequestMapping("/api/form/chatbi-trust")
public class ChatBiTrustController {

    private final ChatBiTrustService service;

    public ChatBiTrustController(ChatBiTrustService service) {
        this.service = service;
    }

    @GetMapping("/coverage")
    public ApiResponse<Map<String, Object>> coverage(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.coverage());
        } catch (Exception e) {
            return ApiResponse.fail(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }
}
