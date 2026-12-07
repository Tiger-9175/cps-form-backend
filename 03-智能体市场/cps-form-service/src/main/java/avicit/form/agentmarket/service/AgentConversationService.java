package avicit.form.agentmarket.service;

import avicit.form.agentmarket.common.PageResult;
import avicit.form.agentmarket.dao.AgentConversationDao;
import avicit.form.agentmarket.dao.AgentInvokeLogDao;
import avicit.form.agentmarket.dao.AgentMarketDao;
import avicit.form.agentmarket.dao.AgentMessageDao;
import avicit.form.agentmarket.dify.service.DifyService;
import avicit.form.agentmarket.dto.AgentChatAttachment;
import avicit.form.agentmarket.dto.AgentConversationCreateRequest;
import avicit.form.agentmarket.entity.AgentConversation;
import avicit.form.agentmarket.entity.AgentInvokeLog;
import avicit.form.agentmarket.entity.AgentMessage;
import avicit.form.agentmarket.entity.DataAgent;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 人机交互会话服务（个人交互历史 + 流式对话）。
 *
 * <p>本服务取代此前「iframe 直连智能体地址」的方式，把对话搬回平台内：</p>
 * <ul>
 *   <li><b>个人历史</b>：会话与消息均按 {@code X-User-Id} 归属，用户只能看到自己的；</li>
 *   <li><b>流式窗体</b>：以 SSE 逐段下发增量，前端边收边渲染；</li>
 *   <li><b>可追溯</b>：提问与回答原文落库，失败也保留已生成的部分并标记 FAIL。</li>
 * </ul>
 *
 * <p>所有会话读写都先做归属校验（{@link #requireOwned}），越权一律拒绝。</p>
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
// bean 名显式指定：与内网其他项目合并部署时，避免同名类撞 bean 名
@Service("agentConversationService")
@DS("lcqd")
public class AgentConversationService {

    private static final Logger log = LoggerFactory.getLogger(AgentConversationService.class);

    /** 自动生成标题的最大长度（取首问前 N 字） */
    private static final int MAX_TITLE_LEN = 40;

    /** 失败原因落库截断长度 */
    private static final int MAX_ERROR_LEN = 900;

    /** 单次提问最多携带的附件数（Dify 侧一次消息的 files 数量有限，过多会被拒） */
    private static final int MAX_ATTACHMENTS = 5;

    /** 单个附件大小上限（Dify 文档类默认 15MB） */
    private static final long MAX_ATTACHMENT_BYTES = 15L * 1024 * 1024;

    private final AgentConversationDao agentConversationDao;

    private final AgentMessageDao agentMessageDao;

    private final AgentMarketDao agentMarketDao;

    private final AgentInvokeLogDao agentInvokeLogDao;

    private final DifyService difyService;

    /** 单位解析（埋点快照用） */
    private final AgentOrgResolver agentOrgResolver;

    /** 三期：行为事件（漏斗） */
    private final AgentAnalyticsService agentAnalyticsService;

    public AgentConversationService(
        AgentConversationDao agentConversationDao,
        AgentMessageDao agentMessageDao,
        AgentMarketDao agentMarketDao,
        AgentInvokeLogDao agentInvokeLogDao,
        DifyService difyService,
        AgentOrgResolver agentOrgResolver,
        AgentAnalyticsService agentAnalyticsService) {
        this.agentConversationDao = agentConversationDao;
        this.agentMessageDao = agentMessageDao;
        this.agentMarketDao = agentMarketDao;
        this.agentInvokeLogDao = agentInvokeLogDao;
        this.difyService = difyService;
        this.agentOrgResolver = agentOrgResolver;
        this.agentAnalyticsService = agentAnalyticsService;
    }

    // ==================== 会话 ====================

    /**
     * 我的会话分页列表（个人交互历史）。
     *
     * @param agentId 可选，只看某个智能体的会话
     * @param keyword 可选，按标题 / 智能体名模糊匹配
     */
    public PageResult<AgentConversation> list(String userId, Long agentId, String keyword, int pageNum, int pageSize) {
        int pn = Math.max(pageNum, 1);
        int ps = Math.max(pageSize, 1);
        Map<String, Object> params = new HashMap<>();
        params.put("userId", userId);
        params.put("offset", (pn - 1) * ps);
        params.put("limit", ps);
        if (agentId != null) {
            params.put("agentId", agentId);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            params.put("keyword", keyword.trim());
        }
        return new PageResult<>(agentConversationDao.findPage(params), agentConversationDao.countPage(params), pn, ps);
    }

    /** 某会话的消息（按时间正序），仅会话归属人可读 */
    public List<AgentMessage> listMessages(String userId, Long conversationId) {
        requireOwned(userId, conversationId);
        return agentMessageDao.findByConversation(conversationId);
    }

    /** 新建会话（默认标题「新对话」，首问后自动替换） */
    public AgentConversation create(String userId, String userName, AgentConversationCreateRequest request) {
        DataAgent agent = agentMarketDao.findById(request.getAgentId());
        if (agent == null) {
            throw new RuntimeException("智能体不存在：id=" + request.getAgentId());
        }
        AgentConversation conversation = new AgentConversation();
        conversation.setAgentId(agent.getId());
        // 名称以库中为准，避免前端传旧名
        conversation.setAgentName(agent.getAgentName());
        conversation.setUserId(userId);
        conversation.setUserName(userName);
        String title = request.getTitle();
        conversation.setTitle(isBlank(title) ? AgentConversation.DEFAULT_TITLE : trimTo(title.trim(), 200));
        conversation.setCreateBy(userId);
        conversation.setUpdateBy(userId);
        agentConversationDao.insert(conversation);
        // 漏斗第二步：发起对话（只记动作，回答质量仍看调用日志）
        agentAnalyticsService.record(avicit.form.agentmarket.entity.AgentEvent.TYPE_CHAT_START,
                agent.getId(), agent.getAgentName(), userId, userName, conversation.getId(), null, null);
        log.info("新建人机交互会话：id={}, agentId={}, userId={}", conversation.getId(), agent.getId(), userId);
        return agentConversationDao.findByIdAndUser(conversation.getId(), userId);
    }

    /** 会话重命名（仅本人） */
    public void rename(String userId, Long conversationId, String title) {
        if (isBlank(title)) {
            throw new RuntimeException("会话标题不能为空");
        }
        int rows = agentConversationDao.rename(conversationId, trimTo(title.trim(), 200), userId, userId);
        if (rows == 0) {
            throw new RuntimeException("会话不存在或无权操作");
        }
    }

    /** 删除会话（逻辑删除，连带清空消息） */
    public void remove(String userId, Long conversationId) {
        int rows = agentConversationDao.softDelete(conversationId, userId, userId);
        if (rows == 0) {
            throw new RuntimeException("会话不存在或无权操作");
        }
        agentMessageDao.softDeleteByConversation(conversationId);
        log.info("删除人机交互会话：id={}, userId={}", conversationId, userId);
    }

    /** 清空会话消息（保留会话本身，便于继续追问） */
    public void clear(String userId, Long conversationId) {
        requireOwned(userId, conversationId);
        agentMessageDao.softDeleteByConversation(conversationId);
    }

    // ==================== 流式对话 ====================

    /**
     * 流式对话：提问落库 → 转发 Dify 流式 → 逐段下发 → 回答落库。
     *
     * <p>SSE 事件约定（每条都是 {@code data: {json}}）：</p>
     * <ul>
     *   <li>{@code {"type":"meta","conversationId":1,"userMessageId":10,"title":"..."}} — 已受理</li>
     *   <li>{@code {"type":"chunk","answer":"增量文本"}} — 增量</li>
     *   <li>{@code {"type":"done","conversationId":1,"messageId":11,"costMs":1234}} — 完成</li>
     *   <li>{@code {"type":"error","message":"..."}} — 失败（可能出现在任意阶段）</li>
     * </ul>
     */
    public void chat(String userId, String userName, Long conversationId, String question,
                     List<AgentChatAttachment> attachments, HttpServletResponse response) {
        response.setContentType("text/event-stream;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-cache, no-transform");
        // ★ 不设置 Connection（hop-by-hop 头）：部分网关/HTTP2 场景会因此直接重置连接，
        // 表现就是前端 Failed to fetch。交给容器自己管理。
        // 关闭 Nginx / 网关的缓冲，否则前端会「一次性收到全文」而非流式
        response.setHeader("X-Accel-Buffering", "no");

        PrintWriter writer;
        try {
            writer = response.getWriter();
        } catch (IOException e) {
            log.warn("流式对话获取输出流失败：{}", e.getMessage());
            return;
        }

        long start = System.currentTimeMillis();
        AgentConversation conversation = null;
        Long agentId = null;
        String agentName = null;

        try {
            // 附件：只接受「已上传到 Dify 的文件引用」，并受智能体开关约束
            final List<AgentChatAttachment> files = normalizeAttachments(attachments);
            if (isBlank(question) && files.isEmpty()) {
                emit(writer, errorEvent("问题不能为空"));
                return;
            }
            final String q = question == null ? "" : question.trim();
            conversation = requireOwned(userId, conversationId);
            agentId = conversation.getAgentId();
            DataAgent agent = agentMarketDao.findById(agentId);
            if (agent == null) {
                emit(writer, errorEvent("智能体不存在，可能已下线"));
                return;
            }
            agentName = agent.getAgentName();
            if (isBlank(agent.getDifyAppKey())) {
                emit(writer, errorEvent("该智能体未绑定对话应用（缺少 Dify AppKey），无法在平台内对话"));
                return;
            }
            if (!files.isEmpty() && !Boolean.TRUE.equals(agent.getAllowAttachment())) {
                emit(writer, errorEvent("该智能体未开启附件上传，请移除附件后重试"));
                return;
            }

            // 1) 提问先落库：即使后续失败，历史里也能看到用户问过什么（附件只记元数据）
            AgentMessage userMessage = saveMessage(conversation, userId, AgentMessage.ROLE_USER, q,
                    AgentMessage.STATUS_SUCCESS, null, null, attachmentsJson(files));
            touchConversation(conversation, null, 1);

            // 2) 首问补标题（默认标题或空标题时），让历史列表可辨识；纯附件提问用文件名兜底
            String title = conversation.getTitle();
            if (isBlank(title) || AgentConversation.DEFAULT_TITLE.equals(title)) {
                String titleSource = isBlank(q) && !files.isEmpty() ? files.get(0).getFileName() : q;
                String autoTitle = trimTo(titleSource, MAX_TITLE_LEN);
                agentConversationDao.rename(conversation.getId(), autoTitle, userId, userId);
                conversation.setTitle(autoTitle);
            }

            // 3) 受理事件：前端据此把「临时消息」替换为真实 ID（用于失败重试/定位）
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("type", "meta");
            meta.put("conversationId", conversation.getId());
            meta.put("userMessageId", userMessage.getId());
            meta.put("title", conversation.getTitle());
            emit(writer, meta);

            // 4) 使用次数 +1（与旧的 iframe 模式口径一致：一次对话算一次使用）
            try {
                agentMarketDao.increaseUseCount(agent.getId());
            } catch (Exception e) {
                log.warn("智能体使用次数统计失败：id={}", agent.getId(), e);
            }

            // 5) 流式转发：增量同时写 SSE 与累积（累积文本用于落库）
            final StringBuilder buffer = new StringBuilder();
            final PrintWriter out = writer;
            // 首字延迟：记录第一段增量到达的时刻（0 表示整段没有内容）
            final long[] firstChunkAt = new long[1];
            DifyService.DifyStreamResult result;
            try {
                result = difyService.streamChat(agent.getDifyAppKey(), agent.getDifyBaseUrl(), q, files,
                        conversation.getDifyConversationId(), userId, delta -> {
                            if (firstChunkAt[0] == 0) {
                                firstChunkAt[0] = System.currentTimeMillis();
                            }
                            buffer.append(delta);
                            Map<String, Object> chunk = new LinkedHashMap<>();
                            chunk.put("type", "chunk");
                            chunk.put("answer", delta);
                            emit(out, chunk);
                        });
            } catch (Exception e) {
                long cost = System.currentTimeMillis() - start;
                // 保留已生成的部分内容，并标记失败 —— 用户界面可提示「回答中断」
                AgentMessage failed = saveMessage(conversation, userId, AgentMessage.ROLE_ASSISTANT,
                        buffer.toString(), AgentMessage.STATUS_FAIL, cost, e.getMessage());
                touchConversation(conversation, null, 1);

                Map<String, Object> err = new LinkedHashMap<>();
                err.put("type", "error");
                err.put("message", "回答失败：" + safeMessage(e));
                err.put("conversationId", conversation.getId());
                err.put("messageId", failed.getId());
                err.put("answer", buffer.toString());
                emit(writer, err);

                recordInvoke(agentId, agentName, userId, userName, false, cost, e.getMessage(),
                        conversation.getId(), ttftOf(firstChunkAt[0], start));
                return;
            }

            long cost = System.currentTimeMillis() - start;
            // 优先用 Dify 返回的完整答案；个别工作流应用只在流里给 answer，回退用累积文本
            String fullAnswer = (result != null && !isBlank(result.getAnswer()))
                    ? result.getAnswer() : buffer.toString();
            AgentMessage assistant = saveMessage(conversation, userId, AgentMessage.ROLE_ASSISTANT,
                    fullAnswer, AgentMessage.STATUS_SUCCESS, cost, null);
            // 回写 Dify 会话 ID，下一轮追问带上上下文
            touchConversation(conversation, result == null ? null : result.getConversationId(), 1);

            Map<String, Object> done = new LinkedHashMap<>();
            done.put("type", "done");
            done.put("conversationId", conversation.getId());
            done.put("messageId", assistant.getId());
            done.put("costMs", cost);
            emit(writer, done);

            recordInvoke(agentId, agentName, userId, userName, true, cost, null,
                    conversation.getId(), ttftOf(firstChunkAt[0], start));
            // 漏斗第三步：成功拿到回答
            agentAnalyticsService.record(avicit.form.agentmarket.entity.AgentEvent.TYPE_CHAT_DONE,
                    agentId, agentName, userId, userName, conversation.getId(),
                    assistant.getId(), null);
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - start;
            log.warn("流式对话异常：conversationId={}, userId={}", conversationId, userId, e);
            if (agentId != null) {
                recordInvoke(agentId, agentName, userId, userName, false, cost, e.getMessage(), conversationId, null);
            }
            try {
                emit(writer, errorEvent("对话失败：" + safeMessage(e)));
            } catch (Exception ignored) {
                // 客户端可能已断开，忽略
            }
        }
    }

    /**
     * 非流式对话（兜底）：部分内网网关不支持 SSE，流式请求会直接 Failed to fetch。
     *
     * <p>该接口一次性返回完整回答，仍然正常落库、记调用日志与漏斗事件，
     * 前端在流式失败时可自动改走这里，用户至少能拿到答案。</p>
     */
    public Map<String, Object> chatSync(String userId, String userName, Long conversationId, String question,
                                        List<AgentChatAttachment> attachments) {
        List<AgentChatAttachment> files = normalizeAttachments(attachments);
        if ((question == null || question.trim().isEmpty()) && files.isEmpty()) {
            throw new RuntimeException("问题不能为空");
        }
        String q = question == null ? "" : question.trim();
        AgentConversation conversation = requireOwned(userId, conversationId);
        DataAgent agent = agentMarketDao.findById(conversation.getAgentId());
        if (agent == null) {
            throw new RuntimeException("智能体不存在：id=" + conversation.getAgentId());
        }
        if (agent.getAccessMode() != null && !DataAgent.MODE_EMBED_CHAT.equals(agent.getAccessMode())) {
            throw new RuntimeException("该智能体配置为外部打开模式，不支持平台内对话");
        }
        if (agent.getDifyAppKey() == null || agent.getDifyAppKey().trim().isEmpty()) {
            throw new RuntimeException("该智能体未绑定 Dify 应用（缺少 appKey）");
        }
        if (!files.isEmpty() && !Boolean.TRUE.equals(agent.getAllowAttachment())) {
            throw new RuntimeException("该智能体未开启附件上传，请移除附件后重试");
        }

        long start = System.currentTimeMillis();
        saveMessage(conversation, userId, AgentMessage.ROLE_USER, q,
                AgentMessage.STATUS_SUCCESS, null, null, attachmentsJson(files));
        try {
            Map<String, Object> result = difyService.chatBlocking(agent.getDifyAppKey(), agent.getDifyBaseUrl(),
                    q, files, conversation.getDifyConversationId(), userId);
            long cost = System.currentTimeMillis() - start;
            String answer = result.get("answer") == null ? "" : String.valueOf(result.get("answer"));
            Object difyConv = result.get("conversationId");
            AgentMessage assistant = saveMessage(conversation, userId, AgentMessage.ROLE_ASSISTANT,
                    answer, AgentMessage.STATUS_SUCCESS, cost, null);
            touchConversation(conversation, difyConv == null ? null : String.valueOf(difyConv), 1);
            recordInvoke(agent.getId(), agent.getAgentName(), userId, userName, true, cost, null,
                    conversation.getId(), null);
            agentAnalyticsService.record(avicit.form.agentmarket.entity.AgentEvent.TYPE_CHAT_DONE,
                    agent.getId(), agent.getAgentName(), userId, userName, conversation.getId(),
                    assistant.getId(), "{\"mode\":\"sync\"}");

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("answer", answer);
            data.put("conversationId", conversation.getId());
            data.put("messageId", assistant.getId());
            data.put("costMs", cost);
            return data;
        } catch (Exception e) {
            long cost = System.currentTimeMillis() - start;
            String msg = "回答失败：" + safeMessage(e);
            saveMessage(conversation, userId, AgentMessage.ROLE_ASSISTANT, "",
                    AgentMessage.STATUS_FAIL, cost, msg);
            touchConversation(conversation, null, 1);
            recordInvoke(agent.getId(), agent.getAgentName(), userId, userName, false, cost, msg,
                    conversation.getId(), null);
            throw new RuntimeException(msg);
        }
    }

    // ==================== 内部工具 ====================

    /** 归属校验：会话必须存在、未删除、且属于当前用户 */
    private AgentConversation requireOwned(String userId, Long conversationId) {
        if (conversationId == null) {
            throw new RuntimeException("会话 ID 不能为空");
        }
        AgentConversation conversation = agentConversationDao.findByIdAndUser(conversationId, userId);
        if (conversation == null) {
            throw new RuntimeException("会话不存在或无权访问");
        }
        return conversation;
    }

    /** 消息落库（失败不影响主流程以外的数据一致性，但这里要求必须成功） */
    private AgentMessage saveMessage(AgentConversation conversation, String userId, String role,
                                     String content, String status, Long costMs, String errorMsg) {
        return saveMessage(conversation, userId, role, content, status, costMs, errorMsg, null);
    }

    /**
     * 消息落库（带附件快照）。
     *
     * @param attachmentsJson 附件元数据 JSON（见 {@link #attachmentsJson(List)}），可空
     */
    private AgentMessage saveMessage(AgentConversation conversation, String userId, String role,
                                     String content, String status, Long costMs, String errorMsg,
                                     String attachmentsJson) {
        AgentMessage message = new AgentMessage();
        message.setConversationId(conversation.getId());
        message.setAgentId(conversation.getAgentId());
        message.setUserId(userId);
        message.setRole(role);
        message.setContent(content == null ? "" : content);
        message.setStatus(status);
        message.setCostMs(costMs);
        message.setErrorMsg(errorMsg == null ? null : trimTo(errorMsg, MAX_ERROR_LEN));
        message.setAttachments(attachmentsJson);
        agentMessageDao.insert(message);
        return message;
    }

    /**
     * 附件入参清洗：去掉空项、限制数量与文件名长度，避免把非法 fileId 转发给 Dify。
     *
     * <p>只信任 uploadFileId（来自 Dify 上传接口），文件名仅用于类型推断与展示。</p>
     */
    private List<AgentChatAttachment> normalizeAttachments(List<AgentChatAttachment> attachments) {
        List<AgentChatAttachment> files = new ArrayList<>();
        if (attachments == null || attachments.isEmpty()) {
            return files;
        }
        for (AgentChatAttachment item : attachments) {
            if (item == null || isBlank(item.getUploadFileId())) {
                continue;
            }
            AgentChatAttachment one = new AgentChatAttachment();
            one.setUploadFileId(item.getUploadFileId().trim());
            one.setFileName(isBlank(item.getFileName()) ? "附件" : trimTo(item.getFileName().trim(), 120));
            files.add(one);
            if (files.size() >= MAX_ATTACHMENTS) {
                break;
            }
        }
        return files;
    }

    /** 附件快照 JSON（落库/回放用）；无附件返回 null，避免库里出现空数组字符串 */
    private String attachmentsJson(List<AgentChatAttachment> files) {
        if (files == null || files.isEmpty()) {
            return null;
        }
        try {
            return JSONObject.toJSONString(files);
        } catch (Exception e) {
            log.warn("附件快照序列化失败，本次不记录附件", e);
            return null;
        }
    }

    /**
     * 上传附件：校验智能体能力后即时转发到 Dify，返回文件引用。
     *
     * <p>开关未开启、或智能体不是平台内对话模式时直接拒绝 —— 前端隐藏入口只是体验，
     * 真正的边界必须在服务端。</p>
     *
     * @return {uploadFileId, fileName, fileType, size}
     */
    public Map<String, Object> uploadAttachment(String userId, Long agentId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("请选择要上传的附件");
        }
        DataAgent agent = agentMarketDao.findById(agentId);
        if (agent == null) {
            throw new RuntimeException("智能体不存在：id=" + agentId);
        }
        if (agent.getAccessMode() != null && !DataAgent.MODE_EMBED_CHAT.equals(agent.getAccessMode())) {
            throw new RuntimeException("该智能体不是平台内对话模式，不支持上传附件");
        }
        if (!Boolean.TRUE.equals(agent.getAllowAttachment())) {
            throw new RuntimeException("该智能体未开启附件上传，请联系管理员");
        }
        if (isBlank(agent.getDifyAppKey())) {
            throw new RuntimeException("该智能体未绑定 Dify 应用（缺少 appKey），无法上传附件");
        }
        if (file.getSize() > MAX_ATTACHMENT_BYTES) {
            throw new RuntimeException("附件不能超过 15MB（当前 "
                    + Math.round(file.getSize() / 1024.0 / 1024.0) + "MB）");
        }
        try {
            return difyService.uploadFile(agent.getDifyAppKey(), agent.getDifyBaseUrl(),
                    file.getOriginalFilename(), file.getContentType(), file.getBytes(), userId);
        } catch (IOException e) {
            throw new RuntimeException("读取上传附件失败：" + safeMessage(e));
        }
    }

    private void touchConversation(AgentConversation conversation, String difyConversationId, int delta) {
        try {
            agentConversationDao.touch(conversation.getId(), difyConversationId, delta);
        } catch (Exception e) {
            log.warn("会话活跃度回写失败：id={}", conversation.getId(), e);
        }
    }

    /** 写一条 SSE 事件（data: {json} + 空行） */
    private void emit(PrintWriter writer, Map<String, Object> payload) {
        writer.write("data: " + JSONObject.toJSONString(payload) + "\n\n");
        writer.flush();
    }

    private Map<String, Object> errorEvent(String message) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("type", "error");
        err.put("message", message);
        return err;
    }

    /** 调用日志埋点：度量数据失败绝不能拖垮业务 */
    private void recordInvoke(Long agentId, String agentName, String userId, String userName,
                              boolean success, long costMs, String errorMsg) {
        recordInvoke(agentId, agentName, userId, userName, success, costMs, errorMsg, null, null);
    }

    /**
     * 调用日志埋点（带会话与首字延迟）。
     *
     * @param conversationId 会话 ID（用于从看板下钻到具体会话）
     * @param ttftMs         首字延迟（毫秒）；未收到任何增量时为空
     */
    private void recordInvoke(Long agentId, String agentName, String userId, String userName,
                              boolean success, long costMs, String errorMsg,
                              Long conversationId, Long ttftMs) {
        try {
            AgentInvokeLog record = new AgentInvokeLog();
            record.setAgentId(agentId);
            record.setAgentName(agentName);
            record.setUserId(userId);
            record.setUserName(userName);
            record.setConversationId(conversationId);
            record.setTtftMs(ttftMs);
            // 单位快照：平台接口异常时降级为 null，不影响本次对话
            AgentOrgResolver.OrgInfo org = agentOrgResolver.resolve(userId);
            record.setDeptId(org.getDeptId());
            record.setDeptName(org.getDeptName());
            record.setUnitCode(org.getUnitCode());
            record.setChannel(AgentInvokeLog.CHANNEL_CHAT);
            record.setStatus(success ? AgentInvokeLog.STATUS_SUCCESS : AgentInvokeLog.STATUS_FAIL);
            record.setCostMs(costMs);
            record.setErrorMsg(errorMsg == null ? null : trimTo(errorMsg, MAX_ERROR_LEN));
            agentInvokeLogDao.insert(record);
        } catch (Exception e) {
            log.warn("调用日志写入失败：agentId={}", agentId, e);
        }
    }

    /**
     * 首字延迟：未收到任何增量时返回 null。
     * <p>不写 0 —— 0ms 会被看板当成「极快」，而实际是「一个字都没返回」。</p>
     */
    private Long ttftOf(long firstChunkAt, long start) {
        return firstChunkAt <= 0 ? null : (firstChunkAt - start);
    }

    private String safeMessage(Exception e) {
        String msg = e.getMessage();
        return isBlank(msg) ? e.getClass().getSimpleName() : msg;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private String trimTo(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }
}
