package avicit.form.chatbi.rest;

import avicit.form.chatbi.common.ApiResponse;
import avicit.form.chatbi.common.ChatBiException;
import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.config.ChatBiUserContext;
import avicit.form.chatbi.dto.ChatBiAskRequest;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.service.ChatBiChatService;
import avicit.form.chatbi.service.ChatBiConversationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 智能问数对话接口。
 *
 * <p>POST /api/form/chatbi-chat/ask        同步问答
 * <p>POST /api/form/chatbi-chat/ask/stream SSE 流式问答（事件 step/sql/result/error 不变）
 * <p>POST /api/form/chatbi-chat/clear      清空会话上下文
 * <p>GET  /api/form/chatbi-chat/summary    语义资产摘要
 *
 * <p>身份一律取请求头；取不到直接返回失败，不落 anonymous。</p>
 */
@RestController("chatBiChatController")
@RequestMapping("/api/form/chatbi-chat")
public class ChatBiChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatBiChatController.class);
    private static final ObjectMapper SSE_MAPPER = new ObjectMapper();

    private final ChatBiChatService chatService;
    private final ChatBiConversationService conversationService;
    private final ThreadPoolTaskExecutor executor;

    public ChatBiChatController(ChatBiChatService chatService,
                                ChatBiConversationService conversationService,
                                @Qualifier("chatBiSseExecutor") ThreadPoolTaskExecutor executor) {
        this.chatService = chatService;
        this.conversationService = conversationService;
        this.executor = executor;
    }

    @PostMapping("/ask")
    public ApiResponse<ChatBiAskResult> ask(@RequestBody ChatBiAskRequest request,
                                            HttpServletRequest http) {
        String question = request == null || request.getQuestion() == null
                ? "" : request.getQuestion().trim();
        if (question.isEmpty()) {
            return ApiResponse.fail("问题不能为空");
        }
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            ChatBiAskResult result = chatService.ask(question, request.getSessionId(), user,
                    new ChatBiChatService.StepListener() {
                    }, request.isAppendUser());
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/ask/stream")
    public void askStream(@RequestBody ChatBiAskRequest request,
                          HttpServletRequest http, HttpServletResponse response) throws IOException {
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/event-stream;charset=UTF-8");

        final String question = request == null || request.getQuestion() == null
                ? "" : request.getQuestion().trim();
        final String sessionId = request == null ? null : request.getSessionId();
        final boolean appendUser = request == null || request.isAppendUser();
        PrintWriter writer = response.getWriter();

        if (question.isEmpty()) {
            writeSse(writer, "error", errorPayload("问题不能为空"));
            return;
        }

        final ChatBiUser user;
        try {
            user = ChatBiUserContext.require(http);
        } catch (ChatBiException e) {
            writeSse(writer, "error", errorPayload(e.getMessage()));
            return;
        }

        try {
            ChatBiAskResult result = chatService.ask(question, sessionId, user,
                    new ChatBiChatService.StepListener() {
                        @Override
                        public void onStep(String stage, String message) {
                            Map<String, String> payload = new LinkedHashMap<>();
                            payload.put("stage", stage);
                            payload.put("message", message);
                            writeSse(writer, "step", payload);
                        }

                        @Override
                        public void onSql(String sql, String thought, int attempt) {
                            Map<String, Object> payload = new LinkedHashMap<>();
                            payload.put("sql", sql);
                            payload.put("thought", thought);
                            payload.put("attempt", attempt);
                            writeSse(writer, "sql", payload);
                        }
                    }, appendUser);
            writeSse(writer, "result", result);
            writeSse(writer, "done", java.util.Collections.singletonMap("message", "ok"));
        } catch (Exception e) {
            log.warn("ChatBI SSE failed: {}", e.getMessage());
            writeSse(writer, "error", errorPayload(safeMessage(e)));
            writeSse(writer, "done", java.util.Collections.singletonMap("message", "error"));
        }
    }

    /** 用户主动停止生成。 */
    @PostMapping("/cancel")
    public ApiResponse<Void> cancel(@RequestBody ChatBiAskRequest request, HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            String sessionId = request == null ? null : request.getSessionId();
            if (sessionId != null && !sessionId.trim().isEmpty()) {
                conversationService.verifyOwned(sessionId, user.getUserId());
                chatService.cancel(sessionId);
            }
            return ApiResponse.success("已停止");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @PostMapping("/clear")
    public ApiResponse<Void> clear(@RequestBody ChatBiAskRequest request, HttpServletRequest http) {
        ChatBiUserContext.require(http);
        chatService.clearHistory(request == null ? null : request.getSessionId());
        return ApiResponse.success("已清空");
    }

    /** 基于已落库结果生成结论摘要（需启用大模型）。 */
    @PostMapping("/summarize")
    public ApiResponse<Map<String, Object>> summarize(@RequestBody Map<String, Object> body,
                                                      HttpServletRequest http) {
        try {
            ChatBiUser user = ChatBiUserContext.require(http);
            Object id = body == null ? null : body.get("messageId");
            if (id == null) {
                throw new IllegalArgumentException("messageId 不能为空");
            }
            String summary = chatService.summarize(Long.valueOf(String.valueOf(id)), user);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("summary", summary);
            return ApiResponse.success(data);
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary(HttpServletRequest http) {
        ChatBiUserContext.require(http);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("metricCount", chatService.metricCount());
        payload.put("apiCount", chatService.apiCount());
        return ApiResponse.success(payload);
    }

    private static void writeSse(PrintWriter writer, String eventName, Object payload) {
        try {
            writer.write("event:" + eventName + "\n");
            writer.write("data:" + SSE_MAPPER.writeValueAsString(payload) + "\n\n");
            writer.flush();
        } catch (Exception e) {
            log.debug("ChatBI SSE write skipped: {}", e.getMessage());
        }
    }

    private static void send(SseEmitter emitter, String eventName, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            // 客户端断开等场景，忽略
        }
    }

    private static Map<String, String> errorPayload(String message) {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("message", message == null ? "服务内部错误" : message);
        return payload;
    }

    private static String safeMessage(Exception e) {
        String msg = e.getMessage();
        return msg == null || msg.trim().isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}
