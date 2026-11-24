package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiBenchmarkCase;
import avicit.form.chatbi.service.ChatBiBenchmarkService;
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

/** 统一 Benchmark。 */
@RestController("chatBiBenchmarkController")
@RequestMapping("/api/form/chatbi-benchmark")
public class ChatBiBenchmarkController {

    private final ChatBiBenchmarkService service;

    public ChatBiBenchmarkController(ChatBiBenchmarkService service) {
        this.service = service;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiBenchmarkCase>> list(
            @RequestParam(required = false) String category,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.list(category));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/case")
    public ApiResponse<ChatBiBenchmarkCase> save(@RequestBody ChatBiBenchmarkCase item,
                                                  HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.save(item), "已保存");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @DeleteMapping("/case/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            service.delete(id);
            return ApiResponse.success("已删除");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/seed-goldens")
    public ApiResponse<Map<String, Object>> seedGoldens(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.seedGoldens(), "导入完成");
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @PostMapping("/run")
    public ApiResponse<Map<String, Object>> run(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "100") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(service.runAll(user, category, limit));
        } catch (Exception e) {
            return ApiResponse.fail(message(e));
        }
    }

    @GetMapping("/runs")
    public ApiResponse<List<Map<String, Object>>> runs(
            @RequestParam(required = false) String batchId,
            @RequestParam(defaultValue = "100") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(service.runs(batchId, limit));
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
