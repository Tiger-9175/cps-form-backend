package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.entity.ChatBiSuggestion;
import avicit.form.chatbi.service.ChatBiSuggestionService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

/** 预设问法管理。 */
@RestController("chatBiSuggestionController")
@RequestMapping("/api/form/chatbi-suggestion")
public class ChatBiSuggestionController {

    private final ChatBiSuggestionService suggestionService;

    public ChatBiSuggestionController(ChatBiSuggestionService suggestionService) {
        this.suggestionService = suggestionService;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiSuggestion>> list(@RequestParam(required = false) String position,
                                                    @RequestParam(required = false) Boolean enabledOnly,
                                                    HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            List<ChatBiSuggestion> all = suggestionService.list();
            boolean filterEnabled = Boolean.TRUE.equals(enabledOnly);
            List<ChatBiSuggestion> out = new ArrayList<>();
            for (ChatBiSuggestion s : all) {
                if (position != null && !position.trim().isEmpty()
                        && !position.trim().equalsIgnoreCase(s.getPosition())) {
                    continue;
                }
                if (filterEnabled && (s.getEnabled() == null || s.getEnabled() != 1)) {
                    continue;
                }
                out.add(s);
            }
            return ApiResponse.success(out);
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping
    public ApiResponse<Void> save(@RequestBody ChatBiSuggestion suggestion, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            suggestionService.save(suggestion, user);
            return ApiResponse.success("保存成功");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            suggestionService.delete(id, user);
            return ApiResponse.success("已删除");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
