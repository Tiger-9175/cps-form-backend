package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.service.ChatBiMetricSemanticService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/** 指标语义资产运营入口。 */
@RestController("chatBiMetricSemanticController")
@RequestMapping("/api/form/chatbi-metric/semantic")
public class ChatBiMetricSemanticController {

    private final ChatBiMetricSemanticService service;

    public ChatBiMetricSemanticController(ChatBiMetricSemanticService service) {
        this.service = service;
    }

    @GetMapping("/{metricCode}")
    public ApiResponse<Map<String, Object>> assets(@PathVariable String metricCode,
                                                    HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.assets(metricCode));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/{metricCode}/conflicts")
    public ApiResponse<Map<String, Object>> conflicts(@PathVariable String metricCode,
                                                       HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.conflicts(metricCode));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/alias")
    public ApiResponse<Void> addAlias(@RequestBody Map<String, String> body,
                                      HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            service.addAlias(body.get("metricCode"), body.get("alias"),
                    body.get("source"), user.getUserId());
            return ApiResponse.success("别名已保存");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/alias/{id}")
    public ApiResponse<Void> removeAlias(@PathVariable Long id,
                                         @RequestParam String metricCode,
                                         HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.removeAlias(metricCode, id);
            return ApiResponse.success("别名已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/phrase")
    public ApiResponse<Void> addPhrase(@RequestBody Map<String, String> body,
                                       HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            service.addPhrase(body.get("metricCode"), body.get("question"),
                    body.get("intent"), body.get("expectedOperator"), user.getUserId());
            return ApiResponse.success("典型问法已保存");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/phrase/{id}")
    public ApiResponse<Void> removePhrase(@PathVariable Long id,
                                          @RequestParam String metricCode,
                                          HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.removePhrase(metricCode, id);
            return ApiResponse.success("典型问法已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/negative")
    public ApiResponse<Void> addNegative(@RequestBody Map<String, String> body,
                                         HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            service.addNegative(body.get("metricCode"), body.get("question"),
                    body.get("reason"), user.getUserId());
            return ApiResponse.success("负样本已保存");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/negative/{id}")
    public ApiResponse<Void> removeNegative(@PathVariable Long id,
                                            @RequestParam String metricCode,
                                            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.removeNegative(metricCode, id);
            return ApiResponse.success("负样本已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/field")
    public ApiResponse<Void> saveField(@RequestBody Map<String, String> body,
                                       HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            service.saveField(body.get("metricCode"), body, user.getUserId());
            return ApiResponse.success("字段已保存");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/field/{id}")
    public ApiResponse<Void> removeField(@PathVariable Long id,
                                         @RequestParam String metricCode,
                                         HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.removeField(metricCode, id);
            return ApiResponse.success("字段已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/value")
    public ApiResponse<Void> addValue(@RequestBody Map<String, String> body,
                                      HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.addValue(body.get("metricCode"), body.get("fieldName"),
                    body.get("value"), body.get("aliases"));
            return ApiResponse.success("维度值已保存");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/value/{id}")
    public ApiResponse<Void> removeValue(@PathVariable Long id,
                                         @RequestParam String metricCode,
                                         HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.removeValue(metricCode, id);
            return ApiResponse.success("维度值已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    private static String message(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
