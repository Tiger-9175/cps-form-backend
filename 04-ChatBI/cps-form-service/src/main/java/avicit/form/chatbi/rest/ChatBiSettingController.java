package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiSettingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 运行时设置：指标平台参数 + 大模型参数（API Key 加密存储、只回显掩码）。 */
@RestController("chatBiSettingController")
@RequestMapping("/api/form/chatbi-setting")
public class ChatBiSettingController {

    private final ChatBiSettingService settingService;

    public ChatBiSettingController(ChatBiSettingService settingService) {
        this.settingService = settingService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> get(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(settingService.get());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PutMapping
    public ApiResponse<Map<String, Object>> save(@RequestBody Map<String, String> settings,
                                                 HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(settingService.save(settings, user), "保存成功");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /** 大模型连通性测试（最小请求）。 */
    @PostMapping("/llm/test")
    public ApiResponse<Map<String, Object>> testLlm(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            String reply = settingService.testLlm();
            Map<String, Object> data = new java.util.LinkedHashMap<>();
            data.put("reply", reply);
            return ApiResponse.success(data, "连接成功");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
