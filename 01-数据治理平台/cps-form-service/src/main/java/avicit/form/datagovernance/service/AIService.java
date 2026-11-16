package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dto.AiAnalyzeRequest;
import avicit.form.datagovernance.dto.AiChatRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AI 对话 Service
 * 委托 DeepSeekService 执行 LLM 驱动的数据智能分析。
 * @author datagovernance Team
 */
@Service
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);

    @Autowired
    private DeepSeekService deepSeekService;

    /**
     * 业务方法：chat。
     *
     * @param body Object>
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> chat(Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();
        String message = body != null ? Objects.toString(body.get("message"), "") : "";
        try {
            String analysis = deepSeekService.executeQuery(message,
                    "chat", "chat", new ArrayList<>(), null, null);
            result.put("success", true);
            Map<String, Object> data = new HashMap<>();
            data.put("analysis", analysis);
            data.put("suggestions", buildSuggestions(analysis));
            result.put("data", data);
            result.put("message", "ok");
        } catch (Exception e) {
            log.error("AI 对话异常：{}", e.getMessage(), e);
            result.put("success", false);
            result.put("data", "AI 服务暂时不可用");
            result.put("message", e.getMessage());
        }
        return result;
    }

    /**
     * 分析。
     *
     * @param body Object>
     *
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> analyze(Map<String, Object> body) {
        Map<String, Object> result = new HashMap<>();
        String tableName = body != null ? Objects.toString(body.get("tableName"), "") : "";
        try {
            String prompt = "请分析表 " + tableName + " 的数据治理状况，包括：数据质量、血缘关系、使用频率、优化建议。请用中文回答。";
            String analysis = deepSeekService.executeQuery(prompt,
                    "analyze", "analyze", new ArrayList<>(), null, null);
            Map<String, Object> data = new HashMap<>();
            data.put("tableName", tableName);
            data.put("analysis", analysis);
            data.put("timestamp", System.currentTimeMillis());
            result.put("success", true);
            result.put("data", data);
        } catch (Exception e) {
            log.error("AI 分析表 {} 异常：{}", tableName, e.getMessage(), e);
            result.put("success", false);
            result.put("data", Collections.emptyMap());
        }
        return result;
    }

    private List<String> buildSuggestions(String analysis) {
        List<String> suggestions = new ArrayList<>();
        if (analysis == null || analysis.isEmpty()) return suggestions;
        suggestions.add("查询该表的数据质量控制结果");
        suggestions.add("查看该表的血缘关系图");
        suggestions.add("导出数据质量报告");
        return suggestions;
    }

    /**
     * 业务方法：chat（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param request AI 对话请求 DTO
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> chat(AiChatRequest request) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键
        Map<String, Object> body = new HashMap<>();
        if (request != null) {
            body.put("message", request.getMessage());
        }
        return chat(body);
    }

    /**
     * 分析（DTO 重载）。
     * <p>将 DTO 转为 Map 后委托给原 Map 方法，保持原业务逻辑不变。</p>
     *
     * @param request AI 分析请求 DTO
     * @return Map<String, Object> 结果键值对
     */
    public Map<String, Object> analyze(AiAnalyzeRequest request) {
        // 将 DTO 转为 Map，保持与原 Map 方法一致的键
        Map<String, Object> body = new HashMap<>();
        if (request != null) {
            body.put("content", request.getContent());
            body.put("context", request.getContext());
            body.put("scene", request.getScene());
        }
        return analyze(body);
    }
}
