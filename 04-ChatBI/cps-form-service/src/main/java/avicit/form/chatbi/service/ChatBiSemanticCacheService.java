package avicit.form.chatbi.service;

import avicit.form.chatbi.dao.ChatBiSemApiDao;
import avicit.form.chatbi.dao.ChatBiSemMetricDao;
import avicit.form.chatbi.dao.ChatBiSuggestionDao;
import avicit.form.chatbi.entity.ChatBiSemApi;
import avicit.form.chatbi.entity.ChatBiSemMetric;
import avicit.form.chatbi.entity.ChatBiSuggestion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 语义资产缓存：只加载指标字典 / API 目录 / 预设问法三张小表。
 *
 * <p>刻意<b>不</b>扫描 user_tables / user_tab_columns：内网万表十万字段下
 * 启动期全量扫描会直接拖垮服务（见 16-内网万表十万字段规模适配性评估.md）。</p>
 */
@Service
public class ChatBiSemanticCacheService {

    private static final Logger log = LoggerFactory.getLogger(ChatBiSemanticCacheService.class);

    private final ChatBiSemMetricDao metricDao;
    private final ChatBiSemApiDao apiDao;
    private final ChatBiSuggestionDao suggestionDao;

    private volatile List<ChatBiSemMetric> metrics = Collections.emptyList();
    private volatile List<ChatBiSemApi> apis = Collections.emptyList();
    private volatile List<ChatBiSuggestion> suggestions = Collections.emptyList();

    public ChatBiSemanticCacheService(ChatBiSemMetricDao metricDao,
                                      ChatBiSemApiDao apiDao,
                                      ChatBiSuggestionDao suggestionDao) {
        this.metricDao = metricDao;
        this.apiDao = apiDao;
        this.suggestionDao = suggestionDao;
    }

    @PostConstruct
    public synchronized void load() {
        try {
            this.metrics = Collections.unmodifiableList(new ArrayList<>(metricDao.findAll()));
            this.apis = Collections.unmodifiableList(new ArrayList<>(apiDao.findAll()));
            this.suggestions = Collections.unmodifiableList(
                    new ArrayList<>(suggestionDao.findEnabledByPosition("CHAT")));
            log.info("ChatBI semantic cache loaded: {} metric(s), {} api(s), {} suggestion(s)",
                    metrics.size(), apis.size(), suggestions.size());
        } catch (Exception e) {
            // 表未建/库不可用时不让应用启动失败，页面会显示 0 并在管理端保存后重载
            log.warn("ChatBI semantic cache load failed: {}", e.getMessage());
        }
    }

    public List<ChatBiSemMetric> getMetrics() {
        return metrics;
    }

    public List<ChatBiSemApi> getApis() {
        return apis;
    }

    public List<ChatBiSuggestion> getChatSuggestions() {
        return suggestions;
    }
}
