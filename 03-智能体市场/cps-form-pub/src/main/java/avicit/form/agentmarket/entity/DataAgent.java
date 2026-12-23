package avicit.form.agentmarket.entity;

/**
 * 智能体实体（对应表 DG_AGENT）
 *
 * <p>智能体市场中的智能体，本质是「Dify 平台中已发布应用」的元数据封装：
 * 通过 {@code difyAppKey}（app-xxx）与 {@code difyBaseUrl} 绑定到具体的 Dify 应用，
 * 使用智能体时携带该 key 调用 Dify 的 /chat-messages。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
public class DataAgent extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 唯一业务编码 */
    private String agentCode;

    /** 智能体名称 */
    private String agentName;

    /** 图标地址 */
    private String avatarUrl;

    /** 分类 */
    private String category;

    /** 描述 */
    private String description;

    /** 状态：DRAFT/PUBLISHED/OFFLINE */
    private String status;

    /** 版本号 */
    private String version;

    /** 发布人 ID */
    private String publisherId;

    /** 发布人姓名/团队 */
    private String publisherName;

    /** 应用模式：系统浏览器新窗口 */
    public static final String MODE_EXTERNAL_BROWSER = "EXTERNAL_BROWSER";

    /** 应用模式：当前浏览器新页签 */
    public static final String MODE_NEW_TAB = "NEW_TAB";
    /** 按门户已有菜单路径跳转。 */
    public static final String MODE_PORTAL_TAB = "PORTAL_TAB";
    public static final String MODE_MARKET_TOOL = "MARKET_TOOL";

    /** 应用模式：平台内窗体对话（Dify API Key） */
    public static final String MODE_EMBED_CHAT = "EMBED_CHAT";

    /** 模型来源，默认 DIFY */
    private String modelProvider;

    /**
     * 应用模式：EXTERNAL_BROWSER / NEW_TAB / PORTAL_TAB / EMBED_CHAT / MARKET_TOOL。
     * <p>为空表示历史数据，前端按「有密钥→平台内对话，否则打开地址」兜底。</p>
     */
    private String accessMode;

    /** Dify 服务地址（可空，为空用全局配置） */
    private String difyBaseUrl;

    /** Dify 已发布应用的 API Key(app-xxx) */
    private String difyAppKey;

    /** 门户页卡存菜单路径（如 /caidan），外部应用存访问地址 */
    private String agentUrl;

    /** 系统提示词 */
    private String systemPrompt;

    /** 能力标签 JSON */
    private String capabilities;

    /** 工具 JSON */
    private String tools;

    /** 使用示例 JSON */
    private String examples;

    /** 评分 */
    private Double rating;

    /** 评分人数 */
    private Long ratingCount;

    /** 使用次数 */
    private Long useCount;

    /** 收藏数 */
    private Long favoriteCount;

    /** 评论次数（全部评论含回复数，列表子查询统计，不持久化） */
    private Long reviewCount;

    /**
     * 是否支持平台内对话（已绑定 Dify 应用密钥）。
     *
     * <p>不持久化，由查询语句按 DIFY_APP_KEY 是否存在派生。
     * 前端据此决定「使用区」是人机交互界面还是仅「新窗口打开」。</p>
     */
    private Boolean chatEnabled;

    /**
     * 平台内对话是否允许上传附件（对应 ALLOW_ATTACHMENT，Y/N）。
     *
     * <p>由管理员按智能体人工配置：部分 Dify 工作流以「上传文档」作为起始输入，
     * 不允许上传时前端不展示上传入口，后端也会拒绝附件请求。</p>
     */
    private Boolean allowAttachment;

    public String getAgentCode() { return agentCode; }
    public void setAgentCode(String agentCode) { this.agentCode = agentCode; }

    public String getAgentName() { return agentName; }
    public void setAgentName(String agentName) { this.agentName = agentName; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getPublisherId() { return publisherId; }
    public void setPublisherId(String publisherId) { this.publisherId = publisherId; }

    public String getPublisherName() { return publisherName; }
    public void setPublisherName(String publisherName) { this.publisherName = publisherName; }

    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

    /** 目录展示顺序，未设置排在最后。 */
    private Integer sortNo;

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }

    private String marketClientId;

    @com.fasterxml.jackson.annotation.JsonIgnore
    private String marketProfile;

    public String getMarketProfile() { return marketProfile; }
    public void setMarketProfile(String marketProfile) { this.marketProfile = marketProfile; }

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

    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

    public String getCapabilities() { return capabilities; }
    public void setCapabilities(String capabilities) { this.capabilities = capabilities; }

    public String getTools() { return tools; }
    public void setTools(String tools) { this.tools = tools; }

    public String getExamples() { return examples; }
    public void setExamples(String examples) { this.examples = examples; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public Long getRatingCount() { return ratingCount; }
    public void setRatingCount(Long ratingCount) { this.ratingCount = ratingCount; }

    public Long getUseCount() { return useCount; }
    public void setUseCount(Long useCount) { this.useCount = useCount; }

    public Long getFavoriteCount() { return favoriteCount; }
    public void setFavoriteCount(Long favoriteCount) { this.favoriteCount = favoriteCount; }

    public Long getReviewCount() { return reviewCount; }
    public void setReviewCount(Long reviewCount) { this.reviewCount = reviewCount; }

    public Boolean getChatEnabled() { return chatEnabled; }
    public void setChatEnabled(Boolean chatEnabled) { this.chatEnabled = chatEnabled; }

    public Boolean getAllowAttachment() { return allowAttachment; }
    public void setAllowAttachment(Boolean allowAttachment) { this.allowAttachment = allowAttachment; }
}
