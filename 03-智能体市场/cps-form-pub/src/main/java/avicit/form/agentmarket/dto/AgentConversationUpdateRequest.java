package avicit.form.agentmarket.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 会话重命名入参。
 *
 * @author agentmarket Team
 * @since 2026-11-02
 */
public class AgentConversationUpdateRequest {

    /** 新标题（必填，最长 200 字） */
    @NotBlank(message = "会话标题不能为空")
    @Size(max = 200, message = "会话标题不能超过 200 字")
    private String title;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
}
