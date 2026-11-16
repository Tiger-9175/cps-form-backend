package avicit.form.chatbi.service;

import avicit.form.chatbi.common.ChatBiUser;
import avicit.form.chatbi.dao.ChatBiSubscriptionDao;
import avicit.form.chatbi.dto.ChatBiAskResult;
import avicit.form.chatbi.entity.ChatBiSubscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/** 问数订阅：保存问题、按日/周到期执行、记录最近一次结果。 */
@Service
public class ChatBiSubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiSubscriptionService.class);

    private final ChatBiSubscriptionDao dao;
    private final ChatBiChatService chatService;

    public ChatBiSubscriptionService(ChatBiSubscriptionDao dao,
                                     ChatBiChatService chatService) {
        this.dao = dao;
        this.chatService = chatService;
    }

    public List<ChatBiSubscription> list(String userId) {
        return dao.findByUser(userId);
    }

    public ChatBiSubscription save(ChatBiSubscription input, ChatBiUser user) {
        if (input == null || input.getQuestion() == null || input.getQuestion().trim().isEmpty()) {
            throw new IllegalArgumentException("订阅问题不能为空");
        }
        String frequency = normalizeFrequency(input.getFrequency());
        String name = input.getName() == null || input.getName().trim().isEmpty()
                ? input.getQuestion().trim() : input.getName().trim();
        if (input.getId() != null && input.getId() > 0) {
            int updated = dao.update(input.getId(), user.getUserId(), name,
                    input.getQuestion().trim(), frequency);
            if (updated == 0) {
                throw new IllegalArgumentException("订阅不存在或无权修改");
            }
            return find(input.getId(), user.getUserId());
        }
        ChatBiSubscription item = new ChatBiSubscription();
        item.setUserId(user.getUserId());
        item.setQuestion(input.getQuestion().trim());
        item.setName(name);
        item.setFrequency(frequency);
        item.setEnabled("Y");
        dao.insert(item);
        return item;
    }

    public void setEnabled(Long id, boolean enabled, String userId) {
        if (dao.setEnabled(id, userId, enabled ? "Y" : "N") == 0) {
            throw new IllegalArgumentException("订阅不存在或无权修改");
        }
    }

    public void delete(Long id, String userId) {
        dao.delete(id, userId);
    }

    public ChatBiSubscription runNow(Long id, ChatBiUser user) {
        ChatBiSubscription item = dao.findById(id, user.getUserId());
        if (item == null) {
            throw new IllegalArgumentException("订阅不存在或无权执行");
        }
        ChatBiAskResult result = execute(item);
        dao.markRun(item.getId(), result.isSuccess() ? "PASS" : "FAIL",
                truncate(result.isSuccess() ? result.getSummary() : result.getError(), 2000),
                item.getFrequency());
        return find(item.getId(), user.getUserId());
    }

    /** 每 5 分钟扫描到期订阅；执行失败写入 LAST_STATUS，不影响下一次。 */
    @Scheduled(fixedDelay = 300000L, initialDelay = 60000L)
    public void runDue() {
        List<ChatBiSubscription> due = dao.findDue(20);
        for (ChatBiSubscription item : due) {
            try {
                ChatBiAskResult result = execute(item);
                dao.markRun(item.getId(), result.isSuccess() ? "PASS" : "FAIL",
                        truncate(result.isSuccess() ? result.getSummary() : result.getError(), 2000),
                        item.getFrequency());
            } catch (Exception e) {
                log.warn("ChatBI subscription run failed: id={}, {}", item.getId(), e.getMessage());
                try {
                    dao.markRun(item.getId(), "FAIL", truncate(e.getMessage(), 2000),
                            item.getFrequency());
                } catch (Exception ignored) {
                    // 不阻断其他订阅
                }
            }
        }
    }

    private ChatBiAskResult execute(ChatBiSubscription item) {
        ChatBiUser user = new ChatBiUser(item.getUserId(), item.getUserId(), null, "subscription");
        String sessionId = "sub-" + item.getId() + "-" + System.currentTimeMillis();
        return chatService.ask(item.getQuestion(), sessionId, user,
                new ChatBiChatService.StepListener() {
                }, false);
    }

    private ChatBiSubscription find(Long id, String userId) {
        return dao.findById(id, userId);
    }

    private static String normalizeFrequency(String value) {
        String f = value == null ? "DAILY" : value.trim().toUpperCase(Locale.ROOT);
        if (!"DAILY".equals(f) && !"WEEKLY".equals(f)) {
            throw new IllegalArgumentException("订阅频率只能是 DAILY/WEEKLY");
        }
        return f;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
