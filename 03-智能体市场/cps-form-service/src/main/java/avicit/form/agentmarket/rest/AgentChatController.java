package avicit.form.agentmarket.rest;

import avicit.form.agentmarket.common.ApiResponse;
import avicit.form.agentmarket.common.PageResult;
import avicit.form.agentmarket.dto.AgentChatRequest;
import avicit.form.agentmarket.dto.AgentConversationCreateRequest;
import avicit.form.agentmarket.dto.AgentConversationUpdateRequest;
import avicit.form.agentmarket.entity.AgentConversation;
import avicit.form.agentmarket.entity.AgentMessage;
import avicit.form.agentmarket.service.AgentConversationService;
import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 人机交互对话 Controller（个人交互历史 + 流式对话窗体）。
 *
 * <p>统一前缀 {@code /api/form/agent-chat}，取代此前「iframe 直连智能体地址」：</p>
 *
 * <table border="1">
 *   <tr><th>方法</th><th>路径</th><th>说明</th></tr>
 *   <tr><td>GET</td><td>/conversations</td><td>我的会话分页列表</td></tr>
 *   <tr><td>POST</td><td>/conversations</td><td>新建会话</td></tr>
 *   <tr><td>PUT</td><td>/conversations/{id}</td><td>会话重命名</td></tr>
 *   <tr><td>DELETE</td><td>/conversations/{id}</td><td>删除会话（逻辑删除）</td></tr>
 *   <tr><td>DELETE</td><td>/conversations/{id}/messages</td><td>清空会话消息</td></tr>
 *   <tr><td>GET</td><td>/conversations/{id}/messages</td><td>会话消息（个人历史回放）</td></tr>
 *   <tr><td>POST</td><td>/conversations/{id}/chat</td><td>SSE 流式对话</td></tr>
 * </table>
 *
 * <p>身份一律取请求头 {@code X-User-Id}（前端 encodeURIComponent 编码，此处解码）。
 * 识别不到用户时<b>直接拒绝</b>，绝不按 anonymous 归档 —— 否则所有人的历史会混在一起。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
// bean 名显式指定：与内网其他项目合并部署时，避免同名类撞 bean 名
@RestController("agentChatController")
@RequestMapping("/api/form/agent-chat")
public class AgentChatController {

    @Autowired
    private AgentConversationService agentConversationService;

    /** 读取当前请求头（不依赖各环境版本可能不一致的 RequestContext） */
    private String header(String name) {
        org.springframework.web.context.request.RequestAttributes attrs =
                org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (attrs instanceof org.springframework.web.context.request.ServletRequestAttributes) {
            javax.servlet.http.HttpServletRequest req =
                    ((org.springframework.web.context.request.ServletRequestAttributes) attrs).getRequest();
            return req == null ? null : req.getHeader(name);
        }
        return null;
    }

    /** 还原前端 encodeURIComponent 编码的请求头（中文姓名必须编码后传输） */
    private String decodeHeader(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        if (v.isEmpty()) {
            return null;
        }
        if (v.indexOf('%') < 0) {
            return v;
        }
        try {
            return java.net.URLDecoder.decode(v, "UTF-8");
        } catch (Exception e) {
            return v;
        }
    }

    private String currentUserId() {
        return decodeHeader(header("X-User-Id"));
    }

    private String currentUserName() {
        return decodeHeader(header("X-User-Name"));
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private String requireUserId() {
        String userId = currentUserId();
        if (isBlank(userId) || "anonymous".equalsIgnoreCase(userId.trim())) {
            throw new RuntimeException("无法识别当前登录用户，请重新登录后再使用对话功能");
        }
        return userId.trim();
    }

    /**
     * 我的会话分页列表（个人交互历史）。
     *
     * <p>GET /api/form/agent-chat/conversations</p>
     */
    @GetMapping("/conversations")
    public ApiResponse<List<AgentConversation>> conversations(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false) String keyword) {
        String userId;
        try {
            userId = requireUserId();
        } catch (RuntimeException e) {
            return ApiResponse.fail(e.getMessage());
        }
        PageResult<AgentConversation> page =
                agentConversationService.list(userId, agentId, keyword, pageNum, pageSize);
        return ApiResponse.page(page.getItems(), (int) page.getTotal(), page.getPageNum(), page.getPageSize());
    }

    /**
     * 新建会话。
     *
     * <p>POST /api/form/agent-chat/conversations</p>
     */
    @PostMapping("/conversations")
    public ApiResponse<AgentConversation> createConversation(
            @RequestBody @Valid AgentConversationCreateRequest request) {
        try {
            String userId = requireUserId();
            return ApiResponse.success(
                    agentConversationService.create(userId, currentUserName(), request), "创建成功");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /**
     * 会话重命名。
     *
     * <p>PUT /api/form/agent-chat/conversations/{id}</p>
     */
    @PutMapping("/conversations/{id}")
    public ApiResponse<?> renameConversation(@PathVariable Long id,
                                             @RequestBody @Valid AgentConversationUpdateRequest request) {
        try {
            agentConversationService.rename(requireUserId(), id, request.getTitle());
            return ApiResponse.success("重命名成功");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /**
     * 删除会话（逻辑删除，连带清空消息）。
     *
     * <p>DELETE /api/form/agent-chat/conversations/{id}</p>
     */
    @DeleteMapping("/conversations/{id}")
    public ApiResponse<?> removeConversation(@PathVariable Long id) {
        try {
            agentConversationService.remove(requireUserId(), id);
            return ApiResponse.success("已删除");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /**
     * 清空会话消息（保留会话，继续追问）。
     *
     * <p>DELETE /api/form/agent-chat/conversations/{id}/messages</p>
     */
    @DeleteMapping("/conversations/{id}/messages")
    public ApiResponse<?> clearMessages(@PathVariable Long id) {
        try {
            agentConversationService.clear(requireUserId(), id);
            return ApiResponse.success("已清空");
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /**
     * 会话消息列表（历史回放）。
     *
     * <p>GET /api/form/agent-chat/conversations/{id}/messages</p>
     */
    @GetMapping("/conversations/{id}/messages")
    public ApiResponse<List<AgentMessage>> messages(@PathVariable Long id) {
        try {
            return ApiResponse.success(agentConversationService.listMessages(requireUserId(), id));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /**
     * 流式对话（SSE）。
     *
     * <p>POST /api/form/agent-chat/conversations/{id}/chat</p>
     *
     * <p>响应为 {@code text/event-stream}，每条事件形如
     * {@code data: {"type":"chunk","answer":"…"}}，事件类型见
     * {@link AgentConversationService#chat}。</p>
     */
    @PostMapping(value = "/conversations/{id}/chat", produces = "text/event-stream;charset=UTF-8")
    public void chat(@PathVariable Long id,
                     @RequestBody(required = false) AgentChatRequest request,
                     HttpServletResponse response) {
        String userId;
        try {
            userId = requireUserId();
        } catch (RuntimeException e) {
            // 未识别用户：仍按 SSE 回一条 error 事件，前端只需处理一种响应形态
            prepareSse(response);
            try {
                PrintWriter writer = response.getWriter();
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("type", "error");
                err.put("message", e.getMessage());
                writer.write("data: " + JSONObject.toJSONString(err) + "\n\n");
                writer.flush();
            } catch (Exception ignored) {
                // 响应流不可用时只能放弃
            }
            return;
        }
        String question = request == null ? null : request.getQuestion();
        prepareSse(response);
        agentConversationService.chat(userId, currentUserName(), id, question,
                request == null ? null : request.getAttachments(), response);
    }

    /**
     * 连通性探针（GET，可在浏览器地址栏直接打开）。
     *
     * <p>GET /api/form/agent-chat/ping</p>
     *
     * <p>只返回服务端时间与版本标记，用于内网排查「浏览器能不能到后端」：
     * 地址栏能打开说明网络与路由都通；打不开说明网关/防火墙有问题。</p>
     */
    @GetMapping("/ping")
    public ApiResponse<Map<String, Object>> ping() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "ok");
        data.put("serverTime", System.currentTimeMillis());
        data.put("timeText", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
        data.put("feature", "chat-sync-fallback");
        return ApiResponse.success(data);
    }

    /**
     * SSE 探针（GET）：发一条事件后立即结束，用于判断网关是否放行 text/event-stream。
     *
     * <p>GET /api/form/agent-chat/ping-sse</p>
     *
     * <p>浏览器里执行 {@code new EventSource('/api/form/agent-chat/ping-sse')}
     * 能收到 pong 说明 SSE 通路正常；若 onerror 或一直 pending，则是网关缓冲/超时/拦截。</p>
     */
    @GetMapping("/ping-sse")
    public void pingSse(HttpServletResponse response) {
        prepareSse(response);
        try {
            java.io.PrintWriter writer = response.getWriter();
            writer.write("data: {\"type\":\"pong\",\"serverTime\":" + System.currentTimeMillis() + "}\n\n");
            writer.flush();
        } catch (Exception ignored) {
            // 探针失败无需处理
        }
    }

    /**
     * 非流式对话（兜底）。
     *
     * <p>POST /api/form/agent-chat/conversations/{id}/chat-sync</p>
     *
     * <p>内网网关若不支持 SSE（表现为前端 Failed to fetch），前端会自动改走这里：
     * 一次返回完整回答，会话与消息照常落库。返回 {@code answer / conversationId / messageId / costMs}。</p>
     */
    @PostMapping("/conversations/{id}/chat-sync")
    public ApiResponse<Map<String, Object>> chatSync(@PathVariable Long id,
                                                     @RequestBody(required = false) AgentChatRequest request) {
        try {
            String question = request == null ? null : request.getQuestion();
            return ApiResponse.success(
                    agentConversationService.chatSync(requireUserId(), currentUserName(), id, question,
                            request == null ? null : request.getAttachments()));
        } catch (RuntimeException e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /**
     * 上传对话附件（multipart/form-data）。
     *
     * <p>POST /api/form/agent-chat/files/upload</p>
     *
     * <p>平台只做即时中转：带该智能体绑定的 Dify 密钥转发到 {@code /files/upload}，
     * 返回 Dify 文件 ID 供随后的提问引用（{@code files[].upload_file_id}）。
     * 是否允许上传由智能体配置 {@code ALLOW_ATTACHMENT} 决定，未开启时直接拒绝；
     * 前端隐藏入口只是体验，真正的边界在这里。</p>
     */
    @PostMapping("/files/upload")
    public ApiResponse<Map<String, Object>> uploadFile(@RequestParam("agentId") Long agentId,
                                                       @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        try {
            return ApiResponse.success(
                    agentConversationService.uploadAttachment(requireUserId(), agentId, file));
        } catch (Exception e) {
            return ApiResponse.fail(safeMessage(e));
        }
    }

    /**
     * SSE 响应头：内网网关/反向代理必须知道这是流式响应。
     *
     * <p>缺 {@code X-Accel-Buffering: no} 时 nginx 会把整段响应缓冲到结束才下发，
     * 表现为「前端一直转圈、F12 看不到内容」；{@code no-transform} 防止中间层压缩改写。</p>
     */
    private void prepareSse(HttpServletResponse response) {
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("X-Accel-Buffering", "no");
        // 不设置 Connection：hop-by-hop 头在部分网关/HTTP2 下会导致连接被重置
    }

    private String safeMessage(Exception e) {
        String msg = e.getMessage();
        return isBlank(msg) ? e.getClass().getSimpleName() : msg;
    }
}
