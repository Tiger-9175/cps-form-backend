package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.dto.AiAnalyzeRequest;
import avicit.form.datagovernance.dto.AiChatRequest;
import avicit.form.datagovernance.service.AIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/form/ai")
public class AIController {

    @Autowired
    private AIService aiService;

    /**
     * AI 对话接口（流式输出由前端控制，这里仅做请求转发）
     */
    @PostMapping("/chat")
    public ApiResponse<Map<String, Object>> chat(@RequestBody @Valid AiChatRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        Map<String, Object> result = aiService.chat(request);
        return ApiResponse.of(
                Boolean.TRUE.equals(result.get("success")),
                (Map<String, Object>) result.get("data"),
                (String) result.get("message"));
    }

    /**
     * AI 分析建议
     */
    @PostMapping("/analyze")
    public ApiResponse<Map<String, Object>> analyze(@RequestBody @Valid AiAnalyzeRequest request) {
        // 直接调用 Service 的 DTO 重载方法
        return ApiResponse.success(aiService.analyze(request));
    }
}
