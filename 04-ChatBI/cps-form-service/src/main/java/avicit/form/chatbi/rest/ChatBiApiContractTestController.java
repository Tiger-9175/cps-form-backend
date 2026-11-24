package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiApiContractTestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** API 契约测试与快照。 */
@RestController("chatBiApiContractTestController")
@RequestMapping("/api/form/chatbi-api-contract-test")
public class ChatBiApiContractTestController {

    private final ChatBiApiContractTestService service;

    public ChatBiApiContractTestController(ChatBiApiContractTestService service) {
        this.service = service;
    }

    @PostMapping("/{contractId}/run")
    public ApiResponse<Map<String, Object>> run(@PathVariable Long contractId,
                                                 HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.run(contractId, user));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/run-all")
    public ApiResponse<Map<String, Object>> runAll(HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.runAll(user));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/latest")
    public ApiResponse<Map<String, Object>> latest(@RequestParam String sourceRef,
                                                    HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.latest(sourceRef));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/history")
    public ApiResponse<List<Map<String, Object>>> history(
            @RequestParam String sourceRef,
            @RequestParam(defaultValue = "20") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.history(sourceRef, limit));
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
