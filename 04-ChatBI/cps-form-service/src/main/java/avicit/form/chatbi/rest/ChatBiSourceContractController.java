package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiSourceContract;
import avicit.form.chatbi.service.ChatBiMetricCapabilityService;
import avicit.form.chatbi.service.ChatBiSourceContractService;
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
import java.util.Map;

/** 数据源契约注册与 Canonical Dataset。 */
@RestController("chatBiSourceContractController")
@RequestMapping("/api/form/chatbi-source-contract")
public class ChatBiSourceContractController {

    private final ChatBiSourceContractService service;
    private final ChatBiMetricCapabilityService capabilityService;

    public ChatBiSourceContractController(ChatBiSourceContractService service,
                                          ChatBiMetricCapabilityService capabilityService) {
        this.service = service;
        this.capabilityService = capabilityService;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiSourceContract>> list(
            @RequestParam(required = false) String sourceType,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.list(sourceType));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/capabilities")
    public ApiResponse<List<Map<String, Object>>> capabilities(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(capabilityService.capabilities());
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/{id}")
    public ApiResponse<ChatBiSourceContract> get(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.get(id));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping
    public ApiResponse<ChatBiSourceContract> save(@RequestBody ChatBiSourceContract contract,
                                                   HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.save(contract, user), "契约已保存");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.delete(id);
            return ApiResponse.success("契约已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/sync")
    public ApiResponse<Map<String, Object>> sync(HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.syncFromMetrics(user), "同步完成");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/{id}/validate")
    public ApiResponse<Map<String, Object>> validate(@PathVariable Long id,
                                                      HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.validate(id));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/{id}/dataset")
    public ApiResponse<Map<String, Object>> dataset(@PathVariable Long id,
                                                     HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.dataset(id));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
