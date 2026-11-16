package avicit.form.datagovernance.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import avicit.form.datagovernance.common.DataGovernanceException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DeepSeek AI 服务
 *
 * <p>基于华为 MINDIE 部署的 OpenAI 兼容 API，提供 AI 能力支持。</p>
 *
 * <p>配置项说明（application.properties）：</p>
 * <ul>
 *   <li>deepseek.api.url - DeepSeek / MINDIE API 地址</li>
 *   <li>deepseek.api.key - API Key（如无则留空）</li>
 *   <li>deepseek.model.name - 模型名称，默认deepseek-v3</li>
 * </ul>
 *
 * @author 系统生成
 * @since 2026-07-04
 */
@Service
public class DeepSeekService {
    private static final Logger log = LoggerFactory.getLogger(DeepSeekService.class);

    /** DeepSeek/MINDIE API 地址 */
    @Value("${deepseek.api.url:}")
    private String apiUrl;

    /** API Key（如无则留空） */
    @Value("${deepseek.api.key:}")
    private String apiKey;

    /** 模型名称 */
    @Value("${deepseek.model.name:deepseek-v3}")
    private String modelName;

    /** 温度参数 */
    @Value("${deepseek.temperature:0.7}")
    private double temperature;

    /** 最大Token数 */
    @Value("${deepseek.max-tokens:2000}")
    private int maxTokens;

    /** 连接超时（毫秒），默认 5 秒 */
    @Value("${deepseek.connect-timeout:5000}")
    private int connectTimeout;

    /** 读取超时（毫秒），默认 60 秒（AI 响应可能较慢） */
    @Value("${deepseek.read-timeout:60000}")
    private int readTimeout;

    /** 带超时配置的 RestTemplate */
    private final RestTemplate restTemplate;

    {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 注意：此处 connectTimeout/readTimeout 在实例代码块中无法使用 @Value 注入的值，
        // 改为在 getRestTemplate() 懒初始化中配置
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(60000);
        restTemplate = new RestTemplate(factory);
    }

    /** 获取配置了超时的 RestTemplate（支持 @Value 注入值动态更新） */
    private RestTemplate getRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return new RestTemplate(factory);
    }

    /**
     * 使用 AI 生成 Oracle 建表 DDL
     *
     * @param description 业务描述
     * @param tablespace  表空间
     * @return 生成的 DDL 语句
     */
    public String generateDDL(String description, String tablespace) {
        String prompt = buildDDLPrompt(description, tablespace);
        String response = callChatCompletion(prompt);
        return extractDDL(response);
    }

    /**
     * 构建 DDL 生成提示词
     *
     * <p>构建符合Oracle规范的DDL生成Prompt，包含表命名、字段类型、索引、注释等要求。</p>
     *
     * @param description 业务描述
     * @param tablespace 表空间
     * @return 完整的提示词
     */
    private String buildDDLPrompt(String description, String tablespace) {
        return "你是一个 Oracle 数据库设计专家。请根据以下业务描述，生成完整的 Oracle 建表 DDL 语句。\n\n" +
               "要求：\n" +
               "1. 表名和字段名使用大写下划线命名（UPPER_SNAKE_CASE）\n" +
               "2. 主键字段名为 ID，类型 NUMBER(19)，通过序列自增\n" +
               "3. 必须包含 CREATE_TIME DATE DEFAULT SYSDATE 字段\n" +
               "4. 添加合理的注释（COMMENT）\n" +
               "5. 为常用查询字段创建索引\n" +
               "6. 表空间使用：" + (tablespace != null && !tablespace.isEmpty() ? tablespace : "USERS") + "\n" +
               "7. 只输出 DDL 语句，不要解释说明\n" +
               "8. 使用 CREATE TABLE 语句，不要输出 PL/SQL 块\n" +
               "9. 为每个字段选择合适的数据类型和长度\n\n" +
               "业务描述：\n" + description + "\n\n" +
               "请直接输出 DDL 代码：";
    }

    /**
     * 调用 OpenAI 兼容的 Chat Completion API
     *
     * @param prompt 用户提示词
     * @return AI返回的内容
     * @throws RuntimeException 如果API调用失败
     */
    public String callChatCompletion(String prompt) {
        try {
            // 构建请求体
            Map<String, Object> requestBody = new HashMap<String, Object>();
            requestBody.put("model", modelName);
            List<Map<String, String>> messages = new ArrayList<Map<String, String>>();
            Map<String, String> msg = new HashMap<String, String>();
            msg.put("role", "user");
            msg.put("content", prompt);
            messages.add(msg);
            requestBody.put("messages", messages);
            requestBody.put("temperature", temperature);
            requestBody.put("max_tokens", maxTokens);

            // 构建请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (apiKey != null && !apiKey.isEmpty()) {
                headers.setBearerAuth(apiKey);
            }

            // 发送请求（使用带超时配置的 RestTemplate）
            HttpEntity<Map<String, Object>> entity = new HttpEntity<Map<String, Object>>(requestBody, headers);
            ResponseEntity<Map> response = getRestTemplate().exchange(apiUrl, HttpMethod.POST, entity, Map.class);

            // 解析响应
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, Object> body = response.getBody();
                List<Map<String, Object>> choices = (List<Map<String, Object>>) body.get("choices");
                if (choices != null && !choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    if (message != null && message.get("content") != null) {
                        return (String) message.get("content");
                    }
                }
            }
            throw new DataGovernanceException("API返回格式异常");
        } catch (Exception e) {
            log.error("调用 DeepSeek API 失败: {}", e.getMessage(), e);
            throw new DataGovernanceException("AI服务调用失败：" + e.getMessage());
        }
    }

    /**
     * 从 AI 响应中提取 DDL 代码
     *
     * <p>支持提取markdown代码块中的SQL，或直接返回响应文本。</p>
     *
     * @param responseText AI响应文本
     * @return 提取的DDL代码
     */
    private String extractDDL(String responseText) {
        if (responseText == null || responseText.isEmpty()) return "";
        // 尝试从markdown代码块中提取
        if (responseText.contains("```")) {
            int start = responseText.indexOf("```sql");
            if (start == -1) start = responseText.indexOf("```");
            if (start >= 0) {
                start = responseText.indexOf("\n", start) + 1;
                int end = responseText.indexOf("```", start);
                if (end > start) {
                    return responseText.substring(start, end).trim();
                }
            }
        }
        return responseText.trim();
    }

    /**
     * 执行 AI 查询（带上下文元数据，供 AIService 调用）
     *
     * @param message      用户输入消息/提示词
     * @param type         对话类型（chat / analyze）
     * @param category     分类标签
     * @param contextParams 上下文参数（暂未使用，预留扩展）
     * @param userId       用户ID
     * @param tableName    关联表名（可为空）
     * @return AI 返回的结果文本
     */
    public String executeQuery(String message, String type, String category,
                               List<Map<String, Object>> contextParams, String userId, String tableName) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一个数据分析助手。");
        if (tableName != null && !tableName.isEmpty()) {
            prompt.append("当前关注的表是：").append(tableName).append("。\n");
        }
        prompt.append("\n用户问题：\n").append(message);
        log.info("AI executeQuery: type={}, category={}, userId={}, tableName={}", type, category, userId, tableName);
        return callChatCompletion(prompt.toString());
    }

    /**
     * 检查 AI 服务是否可用
     *
     * <p>配置了 API 地址即认为可用。</p>
     *
     * @return true-可用，false-不可用
     */
    public boolean isServiceAvailable() {
        return apiUrl != null && !apiUrl.isEmpty();
    }
}
