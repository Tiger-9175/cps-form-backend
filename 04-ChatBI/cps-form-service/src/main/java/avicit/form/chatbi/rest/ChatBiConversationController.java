package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.dto.ChatBiBadCase;
import avicit.form.chatbi.dto.ChatBiGoldenCase;
import avicit.form.chatbi.entity.ChatBiConversation;
import avicit.form.chatbi.entity.ChatBiMessage;
import avicit.form.chatbi.service.ChatBiConversationService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/** 服务端会话历史与回答反馈（全部按当前登录用户隔离）。 */
@RestController("chatBiConversationController")
@RequestMapping("/api/form/chatbi-conversation")
public class ChatBiConversationController {

    private final ChatBiConversationService conversationService;

    public ChatBiConversationController(ChatBiConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping("/list")
    public ApiResponse<List<ChatBiConversation>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.list(user.getUserId(), keyword));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping
    public ApiResponse<ChatBiConversation> create(@RequestBody(required = false) Map<String, String> body,
                                                  HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            String title = body == null ? null : body.get("title");
            return ApiResponse.success(conversationService.create(user, title), "已创建");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/{id}/messages")
    public ApiResponse<List<ChatBiMessage>> messages(@PathVariable String id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.messages(id, user.getUserId()));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> rename(@PathVariable String id,
                                    @RequestBody Map<String, String> body,
                                    HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            conversationService.rename(id, user.getUserId(), body == null ? null : body.get("title"));
            return ApiResponse.success("已重命名");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            conversationService.delete(id, user.getUserId());
            return ApiResponse.success("已删除");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @DeleteMapping("/{id}/messages")
    public ApiResponse<Void> clearMessages(@PathVariable String id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            conversationService.clearMessages(id, user.getUserId());
            return ApiResponse.success("已清空");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /** 回退到指定消息之前：删除该消息及其之后的消息。 */
    @DeleteMapping("/{id}/messages/{messageId}")
    public ApiResponse<Void> deleteFromMessage(@PathVariable String id,
                                               @PathVariable Long messageId,
                                               HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            conversationService.deleteFromMessage(id, messageId, user.getUserId());
            return ApiResponse.success("已回退");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/feedback/bad-cases")
    public ApiResponse<List<ChatBiBadCase>> badCases(
            @RequestParam(value = "limit", defaultValue = "50") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.badCases(limit));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/feedback/up-cases")
    public ApiResponse<List<ChatBiBadCase>> upCases(
            @RequestParam(value = "limit", defaultValue = "100") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.upCases(limit));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/feedback/golden-cases")
    public ApiResponse<List<ChatBiGoldenCase>> goldenCases(
            @RequestParam(value = "limit", defaultValue = "100") int limit,
            HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.goldenCases(limit));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/feedback/stats")
    public ApiResponse<Map<String, Object>> badCaseStats(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.badCaseStats());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/feedback/{id}/triage")
    public ApiResponse<Void> triageBadCase(@PathVariable("id") Long id,
                                           @RequestBody(required = false) Map<String, String> body,
                                           HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            Map<String, String> data = body == null ? new java.util.HashMap<>() : body;
            conversationService.triageBadCase(id, data.get("rootCause"),
                    data.get("assignee"), data.get("dueTime"), user);
            return ApiResponse.success(null);
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/feedback/weekly-report")
    public ApiResponse<Map<String, Object>> weeklyReport(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.weeklyReport());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/feedback/golden-cases/stats")
    public ApiResponse<Map<String, Object>> goldenRunStats(HttpServletRequest http) {
        try {
            ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.goldenRunStats());
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/feedback/golden-cases/{id}/run-result")
    public ApiResponse<ChatBiGoldenCase> recordGoldenRun(
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.recordGoldenRun(id, body, user));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PutMapping("/feedback/golden-cases/{id}")
    public ApiResponse<ChatBiGoldenCase> updateGoldenCase(
            @PathVariable("id") Long id,
            @RequestBody ChatBiGoldenCase golden,
            HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.updateGoldenCase(id, golden, user));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/feedback/{id}/resolve")
    public ApiResponse<Void> resolveBadCase(@PathVariable("id") Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            conversationService.resolveBadCase(id, user);
            return ApiResponse.success(null);
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/feedback/{id}/golden")
    public ApiResponse<Map<String, Object>> convertBadCaseToGolden(
            @PathVariable("id") Long id, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            return ApiResponse.success(conversationService.convertBadCaseToGolden(id, user));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/feedback")
    public ApiResponse<Void> feedback(@RequestBody Map<String, Object> body, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            Object id = body == null ? null : body.get("messageId");
            if (id == null) {
                throw new IllegalArgumentException("messageId 不能为空");
            }
            Long messageId = Long.valueOf(String.valueOf(id));
            String rating = body.get("rating") == null ? null : String.valueOf(body.get("rating"));
            String comment = body.get("comment") == null ? null : String.valueOf(body.get("comment"));
            conversationService.feedback(messageId, user, rating, comment);
            return ApiResponse.success("感谢反馈");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
