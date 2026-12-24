package avicit.form.agentmarket.dto;

import javax.validation.constraints.NotNull;

/**
 * 智能体注册请求 DTO
 *
 * <p>采用「管理员提供地址」模式：核心字段为 {@code agentUrl}（管理员提供的
 * 智能体访问地址，如 Dify 分享链接 http://host/workflow/xxx）。市场中使用智能体时
 * 直接打开该地址。{@code difyAppKey} 仅在旧版 API-Key 转发模式下使用（可选）。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
public class AgentRegisterRequest {

    /** 智能体名称 */
    @NotNull
    private String agentName;

    /** 五种应用共用排序。未传时保留旧值，显式传 null 清空。 */
    private Integer sortNo;
    private boolean sortNoProvided;

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
        this.sortNoProvided = true;
    }
    public boolean hasSortNo() { return sortNoProvided; }

    /** 分类 */
    private String category;

    /** 描述 */
    private String description;

    /** 图标地址 */
    private String avatarUrl;

    /** 版本号，默认 v1.0 */
    private String version;

    /** 发布人 ID */
    private String publisherId;

    /** 发布人姓名/团队 */
    private String publisherName;

    /** 模型来源，默认 DIFY */
    private String modelProvider;

    /**
     * 应用模式：
     * EXTERNAL_BROWSER 系统浏览器新窗口 / NEW_TAB 当前浏览器新页签 / PORTAL_TAB 门户页卡 / EMBED_CHAT 平台内窗体对话 / MARKET_TOOL 超市应用。
     * <p>为空时按历史逻辑兜底（有密钥→平台内对话，否则按地址打开）。</p>
     */
    private String accessMode;

    /** Dify 服务地址（可空，为空用全局配置） */
    private String difyBaseUrl;

    /** Dify 已发布应用的 API Key(app-xxx)：平台内对话模式使用，可空 */
    private String difyAppKey;

    /** 门户页卡填写菜单路径（如 /caidan），外部应用填写访问地址 */
    private String agentUrl;

    /**
     * 平台内对话是否允许上传附件（可空，默认不允许）。
     *
     * <p>面向 EMBED_CHAT 模式：部分 Dify 工作流以附件作为输入，
     * 需管理员按应用能力人工开启，开启后对话输入区才出现上传入口。</p>
     */
    private Boolean allowAttachment;

    /** 系统提示词 */
    private String systemPrompt;

    /** 能力标签 JSON */
    private String capabilities;

    /** 工具 JSON */
    private String tools;

    /** 使用示例 JSON */
    private String examples;

    /** 注册后状态，默认 PUBLISHED（也可先存 DRAFT） */
    private String status;

    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getPublisherId() { return publisherId; }
    public void setPublisherId(String publisherId) { this.publisherId = publisherId; }

    public String getPublisherName() { return publisherName; }
    public void setPublisherName(String publisherName) { this.publisherName = publisherName; }

    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

    private String marketClientId;

    private MarketToolSettings marketSettings;

    public MarketToolSettings getMarketSettings() { return marketSettings; }
    public void setMarketSettings(MarketToolSettings marketSettings) { this.marketSettings = marketSettings; }

    public String getMarketClientId() { return marketClientId; }
    public void setMarketClientId(String marketClientId) { this.marketClientId = marketClientId; }

    public String getAccessMode() { return accessMode; }
    public void setAccessMode(String accessMode) { this.accessMode = accessMode; }

    public String getDifyBaseUrl() { return difyBaseUrl; }
    public void setDifyBaseUrl(String difyBaseUrl) { this.difyBaseUrl = difyBaseUrl; }

    public String getDifyAppKey() { return difyAppKey; }
    public void setDifyAppKey(String difyAppKey) { this.difyAppKey = difyAppKey; }

    public String getAgentUrl() { return agentUrl; }
    public void setAgentUrl(String agentUrl) { this.agentUrl = agentUrl; }

    public Boolean getAllowAttachment() { return allowAttachment; }
    public void setAllowAttachment(Boolean allowAttachment) { this.allowAttachment = allowAttachment; }

    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

    public String getCapabilities() { return capabilities; }
    public void setCapabilities(String capabilities) { this.capabilities = capabilities; }

    public String getTools() { return tools; }
    public void setTools(String tools) { this.tools = tools; }

    public String getExamples() { return examples; }
    public void setExamples(String examples) { this.examples = examples; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
