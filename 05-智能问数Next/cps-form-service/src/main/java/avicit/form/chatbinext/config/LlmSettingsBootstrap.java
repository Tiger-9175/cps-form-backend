package avicit.form.chatbinext.config;

import avicit.form.chatbinext.sql.LlmProperties;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 迁移期：环境变量未提供时，只读加载旧 CHATBI_SETTING 的 LLM 配置。 */
@Component("chatBiNextLlmSettingsBootstrap")
@DS("lcqd")
public class LlmSettingsBootstrap {

    private static final Logger log = LoggerFactory.getLogger(LlmSettingsBootstrap.class);

    private final JdbcTemplate jdbcTemplate;
    private final LlmProperties properties;

    @Value("${chatbi-next.llm.load-legacy-settings:true}")
    private boolean loadLegacySettings;

    public LlmSettingsBootstrap(JdbcTemplate jdbcTemplate, LlmProperties properties) {
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
    }

    @PostConstruct
    public void load() {
        if (!loadLegacySettings) {
            return;
        }
        // @PostConstruct 由容器直接回调，不经过 AOP 代理，@DS 不会生效，这里显式切换数据源。
        DynamicDataSourceContextHolder.push("lcqd");
        try {
            Map<String, String> stored = new LinkedHashMap<>();
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT SETTING_KEY, SETTING_VALUE FROM LCQD.CHATBI_SETTING "
                            + "WHERE SETTING_KEY LIKE 'llm.%'");
            for (Map<String, Object> row : rows) {
                Object key = row.get("SETTING_KEY");
                Object value = row.get("SETTING_VALUE");
                if (key != null) {
                    stored.put(String.valueOf(key), value == null ? null : String.valueOf(value));
                }
            }
            if (stored.isEmpty()) {
                return;
            }
            if (isBlank(System.getenv("CHATBI_NEXT_LLM_API_KEY"))
                    && isBlank(properties.getApiKey())
                    && !isBlank(stored.get("llm.api-key"))) {
                properties.setApiKey(SecretCipher.decrypt(stored.get("llm.api-key")));
            }
            if (isBlank(System.getenv("CHATBI_NEXT_LLM_BASE_URL"))
                    && !isBlank(stored.get("llm.base-url"))) {
                properties.setBaseUrl(stored.get("llm.base-url"));
            }
            if (isBlank(System.getenv("CHATBI_NEXT_LLM_MODEL"))
                    && !isBlank(stored.get("llm.model"))) {
                properties.setModel(stored.get("llm.model"));
            }
            if (isBlank(System.getenv("CHATBI_NEXT_LLM_ENABLED"))
                    && !isBlank(stored.get("llm.enabled"))) {
                properties.setEnabled(Boolean.parseBoolean(stored.get("llm.enabled")));
            }
            // 新平台固定低温，减少 SQL 形状和列别名漂移
            properties.setTemperature(0D);
            log.info("ChatBI Next LLM loaded from legacy CHATBI_SETTING: enabled={}, model={}",
                    properties.isEnabled(), properties.getModel());
        } catch (Exception e) {
            log.warn("ChatBI Next legacy LLM settings not loaded: {}", e.getMessage());
        } finally {
            DynamicDataSourceContextHolder.poll();
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
