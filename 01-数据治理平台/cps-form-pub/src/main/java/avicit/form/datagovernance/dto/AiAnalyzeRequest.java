package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * AI 分析请求 DTO
 *
 * <p>用于 POST /api/form/ai/analyze 端点的请求体。</p>
 *
 * <p>当前 Service 层 analyze 方法仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AiAnalyzeRequest {

    /** 待分析的内容，必填 */
    @NotBlank
    private String content;
    /** 分析上下文，可选 */
    private String context;
    /** 分析场景，可选 */
    private String scene;

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getContext() { return context; }
    public void setContext(String context) { this.context = context; }

    public String getScene() { return scene; }
    public void setScene(String scene) { this.scene = scene; }
}
