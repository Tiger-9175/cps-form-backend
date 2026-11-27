package avicit.form.chatbinext.sql;

import avicit.form.chatbinext.dto.GeneratedSql;
import avicit.form.chatbinext.semantic.SemanticColumn;
import avicit.form.chatbinext.semantic.SemanticDataset;
import avicit.form.chatbinext.semantic.SemanticRegistry;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component("chatBiNextLlmSqlGenerator")
public class LlmSqlGenerator {

    private final SemanticRegistry registry;
    private final LlmProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LlmSqlGenerator(SemanticRegistry registry, LlmProperties properties) {
        this.registry = registry;
        this.properties = properties;
    }

    public GeneratedSql generate(String question) {
        return generate(question, null, null);
    }

    public GeneratedSql generate(String question, String error, String previousSql) {
        if (!properties.isEnabled() || properties.getApiKey() == null
                || properties.getApiKey().trim().isEmpty()) {
            throw new IllegalStateException("LLM SQL 生成未启用");
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getTimeoutMs());
        factory.setReadTimeout(properties.getTimeoutMs());
        RestTemplate rest = new RestTemplate(factory);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("temperature", properties.getTemperature());
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("system", systemPrompt()));
        String userPrompt = "问题：" + question;
        if (previousSql != null && !previousSql.trim().isEmpty()) {
            userPrompt += "\n上一次 SQL：\n" + previousSql
                    + "\n执行错误：" + (error == null ? "未知" : error)
                    + "\n请只修正 SQL，不要解释。";
        }
        messages.add(message("user", userPrompt));
        body.put("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(properties.getApiKey().trim());
        String url = properties.getBaseUrl().replaceAll("/$", "") + "/chat/completions";
        String response = rest.postForObject(url, new HttpEntity<>(body, headers), String.class);
        String content = extractContent(response);
        String sql = extractSql(content);
        GeneratedSql generated = new GeneratedSql();
        generated.setSql(sql);
        generated.setExplanation("LLM 基于语义模型生成 SQL，已进入安全校验。");
        return generated;
    }

    private String extractContent(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.size() == 0) {
                throw new IllegalStateException("LLM 未返回 choices");
            }
            return choices.get(0).path("message").path("content").asText("");
        } catch (Exception e) {
            throw new IllegalStateException("LLM 响应解析失败: " + e.getMessage(), e);
        }
    }

    private String extractSql(String content) {
        if (content == null) {
            throw new IllegalStateException("LLM 未返回 SQL");
        }
        String text = content.trim();
        int code = text.indexOf("```");
        if (code >= 0) {
            int start = text.indexOf('\n', code);
            int end = text.indexOf("```", start + 1);
            if (start >= 0 && end > start) {
                text = text.substring(start + 1, end).trim();
            }
        }
        int select = text.toUpperCase().indexOf("SELECT");
        if (select < 0) {
            select = text.toUpperCase().indexOf("WITH");
        }
        if (select < 0) {
            throw new IllegalStateException("LLM 未返回 SELECT/WITH SQL");
        }
        text = text.substring(select).trim();
        if (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    private Map<String, String> message(String role, String content) {
        Map<String, String> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    private String systemPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("你是企业数据分析 SQL 生成器。只能使用下面列出的表，禁止编造表/字段。\n");
        sb.append("只输出一条 Oracle SELECT 或 WITH 查询，不要 Markdown，不要解释。\n");
        sb.append("不要写 FETCH FIRST / ROWNUM；执行层统一限制返回 50 行。\n");
        sb.append("计数问题只返回一列 AS \"数量\"；分组统计返回所有分组维度 + COUNT(*) AS \"数量\"，单维度别名用 \"名称\"，多维度保留业务名，不要漏维度。\n");
        sb.append("\"有多少个/多少条/总数\"必须只做 COUNT(*)，不要 GROUP BY；只有明确\"按/各/分组\"才 GROUP BY。\n");
        sb.append("问题出现前N条/最近N条时，必须 FETCH FIRST N ROWS ONLY；其余情况不要写 FETCH。\n");
        sb.append("明细问题只返回语义模型声明的默认列，列名保持 NAME 原文，不要翻译成中文别名，不要 SELECT *，不要额外返回 ID/外键列。\n");
        sb.append("分组统计的分组维度和指标列名必须是 \"名称\" 和 \"数量\"。\n");
        sb.append("按业务域统计业务对象时，以 DG_BUSINESS_OBJECT 为主表 JOIN DG_BUSINESS_DOMAIN，不要以业务域表为主表。\n");
        sb.append("示例：\n");
        sb.append("问：数据治理业务对象有哪些\n");
        sb.append("SQL：SELECT BUSINESS_CODE, BUSINESS_NAME, STATUS, QUALITY_SCORE, TRUST_SCORE FROM LCQD.DG_BUSINESS_OBJECT\n");
        sb.append("问：最近成果记录\n");
        sb.append("SQL：SELECT RESULT_CODE, RESULT_NAME, STATUS, OWNER_USER, OWNER_ORG, PUBLISH_TIME FROM LCQD.RS_RECORD ORDER BY PUBLISH_TIME DESC\n");
        sb.append("问：按分类统计成果数量\n");
        sb.append("SQL：SELECT c.CATEGORY_NAME AS \"名称\", COUNT(*) AS \"数量\" FROM LCQD.RS_RECORD r JOIN LCQD.RS_CATEGORY c ON r.CATEGORY_ID = c.ID GROUP BY c.CATEGORY_NAME ORDER BY \"数量\" DESC\n");
        sb.append("问：数据治理业务对象前 10 条\n");
        sb.append("SQL：SELECT BUSINESS_CODE, BUSINESS_NAME, STATUS FROM LCQD.DG_BUSINESS_OBJECT FETCH FIRST 10 ROWS ONLY\n");
        sb.append("问：各同步状态和操作人的记录数量\n");
        sb.append("SQL：SELECT RESULT_STATUS AS \"状态\", OPERATOR AS \"操作人\", COUNT(*) AS \"数量\" FROM LCQD.RS_SYNC_LOG GROUP BY RESULT_STATUS, OPERATOR\n");
        sb.append("问：各数仓分层的模型数量\n");
        sb.append("SQL：SELECT LAYER_CODE AS \"分层\", COUNT(*) AS \"数量\" FROM LCQD.DG_DM_MODEL GROUP BY LAYER_CODE ORDER BY \"数量\" DESC\n");
        sb.append("明确要求过滤时，只使用业务码值，不要把中文直接当数据库值；维度值必须使用完整原值，不要增删“分类”等后缀。\n");
        sb.append("状态取值映射：RS_RECORD.STATUS: 已发布=PUBLISHED, 草稿=DRAFT；"
                + "RS_SYNC_LOG.RESULT_STATUS: 成功=SUCCESS, 失败=FAILED, 空=EMPTY；"
                + "DG_DM_LOGICAL_FIELD.IS_PRIMARY_KEY / IS_FOREIGN_KEY: 1=是, 0=否。\n");
        sb.append("语义模型：\n");
        for (SemanticDataset dataset : registry.datasets()) {
            sb.append("- 数据集 ").append(dataset.getCode()).append(" / ")
                    .append(dataset.getName()).append("，表 ")
                    .append(dataset.qualifiedTable()).append("\n");
            for (SemanticColumn column : dataset.getColumns()) {
                sb.append("  - ").append(column.getName())
                        .append(" (").append(column.getBusinessName()).append(")")
                        .append(" role=").append(column.getRole()).append("\n");
            }
        }
        sb.append("允许的关系：\n");
        registry.relations().forEach(r -> sb.append("- ")
                .append(r.getLeftDataset()).append(".").append(r.getLeftColumn())
                .append(" = ").append(r.getRightDataset()).append(".").append(r.getRightColumn())
                .append("\n"));
        return sb.toString();
    }
}
