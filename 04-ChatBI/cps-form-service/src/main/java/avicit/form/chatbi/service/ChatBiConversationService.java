package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiConversationDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import avicit.form.chatbi.dao.ChatBiFeedbackDao;
import avicit.form.chatbi.dto.ChatBiBadCase;
import avicit.form.chatbi.dto.ChatBiGoldenCase;
import avicit.form.chatbi.dao.ChatBiMessageDao;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.entity.ChatBiConversation;
import avicit.form.chatbi.entity.ChatBiFeedback;
import avicit.form.chatbi.entity.ChatBiMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 服务端会话与消息：问数链路自动落库，前端按用户拉取。
 *
 * <p>会话按 USER_ID 隔离；助手消息保存完整 {@link ChatBiAskResult} JSON 快照，
 * 刷新后可还原图表/表格/分析范围。</p>
 */
@Service
public class ChatBiConversationService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiConversationService.class);
    private static final int TITLE_MAX = 30;

    private final ChatBiConversationDao conversationDao;
    private final ChatBiMessageDao messageDao;
    private final ChatBiFeedbackDao feedbackDao;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatBiConversationService(ChatBiConversationDao conversationDao,
                                     ChatBiMessageDao messageDao,
                                     ChatBiFeedbackDao feedbackDao) {
        this.conversationDao = conversationDao;
        this.messageDao = messageDao;
        this.feedbackDao = feedbackDao;
    }

    /** 问数前确保会话存在；ID 由前端生成（sessionId），为空则服务端生成。 */
    public ChatBiConversation ensure(String id, ChatBiUser user) {
        String conversationId = isBlank(id) ? newId() : id.trim();
        ChatBiConversation existing = conversationDao.findById(conversationId);
        if (existing != null) {
            if (!user.getUserId().equals(existing.getUserId()) || "1".equals(existing.getDelFlag())) {
                log.warn("ChatBI conversation denied: op=ensure, id={}, currentUser={}, owner={}, delFlag={}",
                        conversationId, user.getUserId(), existing.getUserId(), existing.getDelFlag());
                throw new IllegalArgumentException("会话不存在或无权访问");
            }
            conversationDao.touch(conversationId);
            existing.setLastTime(new Date());
            return existing;
        }
        ChatBiConversation conversation = new ChatBiConversation();
        conversation.setId(conversationId);
        conversation.setUserId(user.getUserId());
        conversation.setUserName(user.getUserName());
        conversation.setLastTime(new Date());
        conversationDao.insert(conversation);
        return conversation;
    }

    /** 新建空会话（前端“新建对话”立即出现在侧栏）。 */
    public ChatBiConversation create(ChatBiUser user, String title) {
        ChatBiConversation conversation = new ChatBiConversation();
        conversation.setId(newId());
        conversation.setUserId(user.getUserId());
        conversation.setUserName(user.getUserName());
        conversation.setTitle(isBlank(title) ? "新对话" : truncate(title.trim(), 200));
        conversation.setLastTime(new Date());
        conversationDao.insert(conversation);
        return conversation;
    }

    public List<ChatBiConversation> list(String userId, String keyword) {
        return conversationDao.findByUser(userId, keyword == null ? null : keyword.trim());
    }

    /** 会话消息 + 当前用户的反馈状态。 */
    public List<ChatBiMessage> messages(String conversationId, String userId) {
        ChatBiConversation conversation = requireOwned(conversationId, userId);
        List<ChatBiMessage> list = messageDao.findByConversation(conversation.getId());
        List<ChatBiFeedback> feedbacks = feedbackDao.findByConversation(conversationId, userId);
        Map<Long, String> ratings = new LinkedHashMap<>();
        for (ChatBiFeedback f : feedbacks) {
            ratings.put(f.getMessageId(), f.getRating());
        }
        for (ChatBiMessage m : list) {
            m.setFeedbackRating(ratings.get(m.getId()));
        }
        return list;
    }

    public Long appendUser(String conversationId, String question) {
        ChatBiMessage message = new ChatBiMessage();
        message.setConversationId(conversationId);
        message.setRole("user");
        message.setContent(question);
        message.setStatus("done");
        messageDao.insert(message);
        return message.getId();
    }

    /** 助手结果落库；返回 messageId 并回填到结果对象。 */
    public Long appendAssistant(String conversationId, ChatBiAskResult result) {
        ChatBiMessage message = new ChatBiMessage();
        message.setConversationId(conversationId);
        message.setRole("assistant");
        message.setContent(result.isSuccess() ? result.getTitle() : result.getError());
        message.setStatus(result.isSuccess() ? "done" : "failed");
        message.setCostMs(result.getElapsedMs());
        try {
            message.setResultJson(objectMapper.writeValueAsString(result));
        } catch (Exception e) {
            log.warn("ChatBI result serialize failed: {}", e.getMessage());
        }
        messageDao.insert(message);
        result.setMessageId(message.getId());
        return message.getId();
    }

    public void updateTitleIfEmpty(String conversationId, String question) {
        conversationDao.updateTitleIfEmpty(conversationId, truncate(question, TITLE_MAX));
    }

    /** 回写助手结果快照（例如结论摘要生成后），刷新后仍可展示。 */
    public void updateAssistantResult(Long messageId, ChatBiAskResult result) {
        try {
            messageDao.updateResultJson(messageId, objectMapper.writeValueAsString(result));
        } catch (Exception e) {
            log.warn("ChatBI result update failed: {}", e.getMessage());
        }
    }

    /** 清空当前会话消息（会话保留，标题重置为“新对话”）。 */
    public void clearMessages(String conversationId, String userId) {
        requireOwned(conversationId, userId);
        messageDao.deleteByConversation(conversationId);
        conversationDao.resetTitle(conversationId, userId);
    }

    /** 删除指定消息及其之后的消息：编辑用户问题 / 重新生成助手回答时回退。 */
    public void deleteFromMessage(String conversationId, Long messageId, String userId) {
        requireOwned(conversationId, userId);
        ChatBiMessage message = messageDao.findById(messageId);
        if (message == null || !conversationId.equals(message.getConversationId())) {
            throw new IllegalArgumentException("消息不存在或无权访问");
        }
        messageDao.deleteFromMessage(conversationId, messageId);
        if (messageDao.countByConversation(conversationId) == 0) {
            conversationDao.resetTitle(conversationId, userId);
        }
    }

    /** 供停止生成等场景校验会话归属。 */
    public void verifyOwned(String conversationId, String userId) {
        requireOwned(conversationId, userId);
    }

    /** 按消息ID取消息并校验归属（结论摘要等后置能力使用）。 */
    public ChatBiMessage requireMessage(Long messageId, String userId) {
        if (messageId == null) {
            throw new IllegalArgumentException("消息ID不能为空");
        }
        ChatBiMessage message = messageDao.findById(messageId);
        if (message == null) {
            throw new IllegalArgumentException("消息不存在");
        }
        requireOwned(message.getConversationId(), userId);
        return message;
    }

    public void rename(String conversationId, String userId, String title) {
        if (isBlank(title)) {
            throw new IllegalArgumentException("会话标题不能为空");
        }
        if (conversationDao.rename(conversationId, userId, truncate(title.trim(), 200)) == 0) {
            throw new IllegalArgumentException("会话不存在或无权访问");
        }
    }

    public void delete(String conversationId, String userId) {
        if (conversationDao.softDelete(conversationId, userId) == 0) {
            throw new IllegalArgumentException("会话不存在或无权访问");
        }
    }

    public void feedback(Long messageId, ChatBiUser user, String rating, String comment) {
        if (messageId == null) {
            throw new IllegalArgumentException("消息ID不能为空");
        }
        if (!"up".equalsIgnoreCase(rating) && !"down".equalsIgnoreCase(rating)) {
            throw new IllegalArgumentException("反馈类型只能是 up 或 down");
        }
        ChatBiMessage message = messageDao.findById(messageId);
        if (message == null) {
            throw new IllegalArgumentException("消息不存在");
        }
        ChatBiConversation conversation = requireOwned(message.getConversationId(), user.getUserId());
        ChatBiFeedback feedback = new ChatBiFeedback();
        feedback.setMessageId(messageId);
        feedback.setConversationId(conversation.getId());
        feedback.setUserId(user.getUserId());
        feedback.setRating(rating.toLowerCase());
        feedback.setCommentText(comment == null ? null : truncate(comment, 1000));
        feedbackDao.upsert(feedback);
    }

    /** 管理端 bad case：最近“不对”反馈。 */
    public List<ChatBiBadCase> badCases(int limit) {
        int n = Math.min(Math.max(limit, 1), 200);
        List<ChatBiBadCase> list = feedbackDao.findRecentBadCases("down", n);
        for (ChatBiBadCase bc : list) {
            classify(bc);
        }
        return list;
    }

    /** 点赞候选：不作为 Bad Case，也不自动进入金句，需运营审核。 */
    public List<ChatBiBadCase> upCases(int limit) {
        int n = Math.min(Math.max(limit, 1), 200);
        List<ChatBiBadCase> list = feedbackDao.findRecentBadCases("up", n);
        for (ChatBiBadCase bc : list) {
            classify(bc);
        }
        return list;
    }

    /** 失败分类：便于 Bad Case 归因和周报。 */
    private static void classify(ChatBiBadCase bc) {
        if (bc == null) {
            return;
        }
        String hit = bc.getHitMode() == null ? "" : bc.getHitMode();
        String result = bc.getResultJson() == null ? "" : bc.getResultJson();
        if (bc.getSelectedMetric() == null || bc.getSelectedMetric().trim().isEmpty()
                || hit.contains("未命中") || "NONE".equalsIgnoreCase(hit)) {
            bc.setFailureType("ROUTE_NO_METRIC");
        } else if (hit.contains("候选") || hit.contains("待澄清")) {
            bc.setFailureType("ROUTE_AMBIGUOUS");
        } else if (result.contains("\"success\":false") || result.contains("\"success\": false")
                || result.contains("\"error\":\"") || result.contains("\"error\": \"")) {
            bc.setFailureType("EXECUTION_FAILED");
        } else if (bc.getLastPlanJson() != null && !bc.getLastPlanJson().trim().isEmpty()) {
            bc.setFailureType("PLAN_FALLBACK");
        } else {
            bc.setFailureType("RESULT_MISMATCH");
        }
    }

    /** Bad Case、金句、失败分类、指标影响面的周报数据。 */
    public Map<String, Object> weeklyReport() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("badCase", badCaseStats());
        data.put("golden", goldenRunStats());

        Map<String, Long> failureTypes = new LinkedHashMap<>();
        Map<String, Long> metricImpact = new LinkedHashMap<>();
        for (ChatBiBadCase bc : badCases(200)) {
            String type = bc.getFailureType() == null ? "UNKNOWN" : bc.getFailureType();
            failureTypes.put(type, failureTypes.getOrDefault(type, 0L) + 1L);
            String metric = bc.getSelectedMetric() == null || bc.getSelectedMetric().trim().isEmpty()
                    ? "(none)" : bc.getSelectedMetric();
            metricImpact.put(metric, metricImpact.getOrDefault(metric, 0L) + 1L);
        }
        data.put("failureTypes", failureTypes);
        data.put("metricImpact", metricImpact);
        return data;
    }

    public List<ChatBiGoldenCase> goldenCases(int limit) {
        return feedbackDao.findGoldenCases(Math.min(Math.max(limit, 1), 200));
    }

    public Map<String, Object> badCaseStats() {
        Map<String, Object> data = new LinkedHashMap<>(feedbackDao.stats());
        data.put("categories", feedbackDao.categoryStats());
        return data;
    }

    /** 归因、分派、SLA。 */
    public void triageBadCase(Long id, String rootCause, String assignee,
                              String dueTime, ChatBiUser user) {
        ChatBiBadCase bc = feedbackDao.findBadCaseById(id);
        if (bc == null) {
            throw new IllegalArgumentException("Bad Case 不存在: " + id);
        }
        feedbackDao.triage(id, trimToNull(rootCause), trimToNull(assignee),
                trimToNull(dueTime), user.getUserId());
    }

    /** 编辑金句回归用例。 */
    public ChatBiGoldenCase updateGoldenCase(Long id, ChatBiGoldenCase input, ChatBiUser user) {
        if (input == null) {
            throw new IllegalArgumentException("金句内容不能为空");
        }
        ChatBiGoldenCase exist = feedbackDao.findGoldenById(id);
        if (exist == null) {
            throw new IllegalArgumentException("金句用例不存在: " + id);
        }
        String status = trimToNull(input.getStatus());
        if (status == null) {
            status = exist.getStatus() == null ? "DRAFT" : exist.getStatus();
        }
        if (!"DRAFT".equalsIgnoreCase(status) && !"ACTIVE".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException("金句状态只能是 DRAFT/ACTIVE");
        }
        String active = trimToNull(input.getActive());
        if (active == null) {
            active = "ACTIVE".equalsIgnoreCase(status) ? "Y" : "N";
        }
        if (!"Y".equalsIgnoreCase(active) && !"N".equalsIgnoreCase(active)) {
            throw new IllegalArgumentException("启用标记只能是 Y/N");
        }
        feedbackDao.updateGolden(id,
                trimToNull(input.getQuestion()) == null ? exist.getQuestion() : input.getQuestion().trim(),
                trimToNull(input.getExpectedNote()),
                trimToNull(input.getExpectedOperator()),
                trimToNull(input.getExpectedRows()),
                trimToNull(input.getExpectedColumns()),
                trimToNull(input.getSetupQuestions()),
                status.toUpperCase(),
                active.toUpperCase(),
                user.getUserId());
        return feedbackDao.findGoldenById(id);
    }

    /** 跑批执行器回写单条结果。 */
    public ChatBiGoldenCase recordGoldenRun(Long id, Map<String, Object> body, ChatBiUser user) {
        ChatBiGoldenCase exist = feedbackDao.findGoldenById(id);
        if (exist == null) {
            throw new IllegalArgumentException("金句用例不存在: " + id);
        }
        Map<String, Object> data = body == null ? new LinkedHashMap<>() : body;
        Object passObj = data.get("pass");
        boolean pass = passObj instanceof Boolean ? (Boolean) passObj
                : passObj != null && ("true".equalsIgnoreCase(String.valueOf(passObj))
                || "PASS".equalsIgnoreCase(String.valueOf(passObj))
                || "Y".equalsIgnoreCase(String.valueOf(passObj)));
        String status = pass ? "PASS" : "FAIL";
        Long actualRows = asLong(data.get("actualRows"));
        String hitMode = data.get("hitMode") == null ? null : String.valueOf(data.get("hitMode"));
        String error = data.get("error") == null ? null : String.valueOf(data.get("error"));
        String batchId = data.get("batchId") == null ? "manual" : String.valueOf(data.get("batchId"));
        Long durationMs = asLong(data.get("durationMs"));
        feedbackDao.updateGoldenRun(id, status, error, actualRows, hitMode);
        feedbackDao.insertGoldenRun(batchId, id, exist.getQuestion(), pass ? "Y" : "N",
                exist.getExpectedRows(), actualRows, hitMode, durationMs, error);
        return feedbackDao.findGoldenById(id);
    }

    public Map<String, Object> goldenRunStats() {
        Map<String, Object> data = new LinkedHashMap<>(feedbackDao.goldenRunStats());
        double active = asDouble(data.get("activeTotal"));
        double passed = asDouble(data.get("passed"));
        data.put("passRate", active <= 0 ? 0D : Math.round(passed * 1000D / active) / 10D);
        data.put("trend", feedbackDao.goldenRunTrend());
        return data;
    }

    private static Long asLong(Object v) {
        if (v == null) return null;
        try { return Long.parseLong(String.valueOf(v)); } catch (Exception e) { return null; }
    }

    private static double asDouble(Object v) {
        if (v == null) return 0D;
        try { return Double.parseDouble(String.valueOf(v)); } catch (Exception e) { return 0D; }
    }

    private static String trimToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    /** 标记 Bad Case 已处理。 */
    public void resolveBadCase(Long id, ChatBiUser user) {
        ChatBiBadCase bc = feedbackDao.findBadCaseById(id);
        if (bc == null) {
            throw new IllegalArgumentException("Bad Case 不存在: " + id);
        }
        feedbackDao.updateStatus(id, "RESOLVED", user.getUserId());
    }

    /** 转金句回归集：生成 DRAFT 用例，并把反馈标记为已处理。 */
    public Map<String, Object> convertBadCaseToGolden(Long id, ChatBiUser user) {
        ChatBiBadCase bc = feedbackDao.findBadCaseById(id);
        if (bc == null) {
            throw new IllegalArgumentException("Bad Case 不存在: " + id);
        }
        if ("Y".equalsIgnoreCase(bc.getGoldenFlag())) {
            throw new IllegalArgumentException("该反馈已转入金句回归集");
        }
        String question = bc.getQuestion() == null ? "" : bc.getQuestion().trim();
        String note = bc.getCommentText() == null || bc.getCommentText().trim().isEmpty()
                ? "来自 Bad Case 反馈" : bc.getCommentText().trim();
        String source = "up".equalsIgnoreCase(bc.getRating()) ? "UP_CANDIDATE" : "BAD_CASE";
        feedbackDao.insertGoldenCase(id, question, note, user.getUserId(), source);
        feedbackDao.updateStatus(id, "RESOLVED", user.getUserId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("feedbackId", id);
        data.put("status", "RESOLVED");
        data.put("golden", true);
        data.put("question", question);
        return data;
    }

    private ChatBiConversation requireOwned(String conversationId, String userId) {
        ChatBiConversation conversation = conversationDao.findById(conversationId);
        if (conversation == null || !userId.equals(conversation.getUserId())
                || "1".equals(conversation.getDelFlag())) {
            log.warn("ChatBI conversation denied: op=requireOwned, id={}, currentUser={}, owner={}, delFlag={}",
                    conversationId, userId,
                    conversation == null ? null : conversation.getUserId(),
                    conversation == null ? null : conversation.getDelFlag());
            throw new IllegalArgumentException("会话不存在或无权访问");
        }
        return conversation;
    }

    private static String newId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        String v = s.trim();
        return v.length() > max ? v.substring(0, max) : v;
    }
}
