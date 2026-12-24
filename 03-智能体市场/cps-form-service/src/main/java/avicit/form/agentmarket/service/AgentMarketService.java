package avicit.form.agentmarket.service;

import avicit.form.agentmarket.common.PageResult;
import avicit.form.agentmarket.dao.AgentConversationDao;
import avicit.form.agentmarket.dao.AgentFavoriteDao;
import avicit.form.agentmarket.dao.AgentInvokeLogDao;
import avicit.form.agentmarket.dao.AgentMarketDao;
import avicit.form.agentmarket.dao.AgentReviewDao;
import avicit.form.agentmarket.dao.AgentTagDao;
import avicit.form.agentmarket.dify.service.DifyService;
import avicit.form.agentmarket.dto.AgentRegisterRequest;
import avicit.form.agentmarket.dto.AgentReviewRequest;
import avicit.form.agentmarket.entity.AgentInvokeLog;
import avicit.form.agentmarket.entity.AgentReview;
import avicit.form.agentmarket.entity.AgentTag;
import avicit.form.agentmarket.entity.DataAgent;
import avicit.form.agentmarket.supermarket.service.MarketToolProfileService;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 智能体市场 Service
 *
 * <p>核心职责：将 Dify 平台（本地 docker 部署）中「已发布的应用」注册为智能体，
 * 并提供列表、详情、上下架与「使用智能体（流式对话）」能力。</p>
 *
 * <p>使用智能体时，根据智能体绑定的 {@code difyAppKey} / {@code difyBaseUrl}
 * 调用 {@link DifyService}，实现「一个智能体对应一个 Dify 应用」。</p>
 *
 * @author agentmarket Team
 * @since 2026-10-22
 */
// bean 名显式指定：与内网其他项目合并部署时，避免同名类撞 bean 名
@Service("agentMarketService")
@DS("lcqd")
public class AgentMarketService {

    private static final Logger log = LoggerFactory.getLogger(AgentMarketService.class);

    private final AgentMarketDao agentMarketDao;

    private final AgentFavoriteDao agentFavoriteDao;

    private final AgentReviewDao agentReviewDao;

    private final AgentTagDao agentTagDao;

    private final AgentInvokeLogDao agentInvokeLogDao;

    private final AgentConversationDao agentConversationDao;

    private final DifyService difyService;

    /** 单位解析（埋点快照用） */
    private final AgentOrgResolver agentOrgResolver;

    /** 三期分析：事件漏斗 / 留存 / 汇总 / 预测 / 告警 */
    private final AgentAnalyticsService agentAnalyticsService;

    private final MarketToolProfileService marketToolProfiles;

    public AgentMarketService(
        AgentMarketDao agentMarketDao,
        AgentFavoriteDao agentFavoriteDao,
        AgentReviewDao agentReviewDao,
        AgentTagDao agentTagDao,
        AgentInvokeLogDao agentInvokeLogDao,
        AgentConversationDao agentConversationDao,
        DifyService difyService,
        AgentOrgResolver agentOrgResolver,
        AgentAnalyticsService agentAnalyticsService,
        MarketToolProfileService marketToolProfiles) {
        this.agentMarketDao = agentMarketDao;
        this.agentFavoriteDao = agentFavoriteDao;
        this.agentReviewDao = agentReviewDao;
        this.agentTagDao = agentTagDao;
        this.agentInvokeLogDao = agentInvokeLogDao;
        this.agentConversationDao = agentConversationDao;
        this.difyService = difyService;
        this.agentOrgResolver = agentOrgResolver;
        this.agentAnalyticsService = agentAnalyticsService;
        this.marketToolProfiles = marketToolProfiles;
    }

    /**
     * 注册智能体，按应用模式保存访问地址及对应的登录配置。
     *
     * @param request 注册表单，超市应用使用访问地址和可选的 CPS 免密客户端 ID
     * @return 新智能体主键 ID
     */
    public Long register(AgentRegisterRequest request) {
        DataAgent agent = new DataAgent();
        agent.setAgentCode(generateAgentCode());
        agent.setAgentName(request.getAgentName());
        agent.setCategory(request.getCategory());
        agent.setDescription(request.getDescription());
        agent.setAvatarUrl(request.getAvatarUrl());
        agent.setVersion(request.getVersion() == null || request.getVersion().trim().isEmpty()
                ? "v1.0" : request.getVersion());
        agent.setPublisherId(request.getPublisherId());
        agent.setPublisherName(resolvePublisherName(request.getPublisherId(), request.getPublisherName()));
        agent.setModelProvider(request.getModelProvider() == null || request.getModelProvider().trim().isEmpty()
                ? "DIFY" : request.getModelProvider());
        // 普通智能体沿用原有访问配置校验，超市应用必须提供有效的访问地址。
        agent.setAccessMode(resolveAccessMode(request.getAccessMode()));
        agent.setDifyAppKey(optionalValidAppKey(request.getDifyAppKey()));
        agent.setDifyBaseUrl(normalizeBaseUrl(request.getDifyBaseUrl()));
        if (DataAgent.MODE_MARKET_TOOL.equals(agent.getAccessMode())) {
            agent.setAgentUrl(marketUrl(request.getAgentUrl()));
            agent.setMarketClientId(marketClientId(request.getMarketClientId()));
        } else {
            agent.setAgentUrl(DataAgent.MODE_PORTAL_TAB.equals(agent.getAccessMode())
                    ? portalPath(request.getAgentUrl()) : normalizeAgentUrl(request.getAgentUrl()));
        }
        agent.setMarketProfile(marketToolProfiles.merge(null,
                DataAgent.MODE_MARKET_TOOL.equals(agent.getAccessMode()) ? request.getMarketSettings() : null,
                request.hasSortNo(), request.getSortNo()));
        // 附件开关：由管理员按 Dify 应用能力人工配置，缺省关闭（不改变历史智能体的形态）
        agent.setAllowAttachment(Boolean.TRUE.equals(request.getAllowAttachment()));
        agent.setSystemPrompt(request.getSystemPrompt());
        agent.setCapabilities(request.getCapabilities());
        agent.setTools(request.getTools());
        agent.setExamples(request.getExamples());
        // 维护页为新建的超市应用传入 DRAFT，其他调用沿用默认发布行为。
        agent.setStatus(request.getStatus() == null || request.getStatus().trim().isEmpty()
                ? "PUBLISHED" : request.getStatus());
        agent.setRating(0.0);
        agent.setRatingCount(0L);
        agent.setUseCount(0L);
        agent.setFavoriteCount(0L);
        agent.setCreateBy(request.getPublisherId());

        agentMarketDao.insert(agent);
        // 日志不落密钥明文：只记录是否绑定与模式
        log.info("智能体注册成功：id={}, name={}, appKeyBound=true, baseUrl={}",
                agent.getId(), agent.getAgentName(), agent.getDifyBaseUrl());
        return agent.getId();
    }

    /**
     * 分页查询智能体列表。
     * <p>{@code publisherId} 传入时按发布人过滤，用于「我的智能体」管理页。</p>
     */
    public PageResult<DataAgent> list(int pageNum, int pageSize, String keyword, String category, String status,
                                      String publisherId, String orderBy) {
        return list(pageNum, pageSize, keyword, category, status, publisherId, orderBy, false);
    }

    public PageResult<DataAgent> list(int pageNum, int pageSize, String keyword, String category, String status,
                                      String publisherId, String orderBy, boolean nativeOnly) {
        int pn = Math.max(pageNum, 1);
        int ps = Math.max(pageSize, 1);
        Map<String, Object> params = new HashMap<>();
        params.put("offset", (pn - 1) * ps);
        params.put("limit", ps);
        params.put("nativeOnly", nativeOnly);
        if (keyword != null && !keyword.trim().isEmpty()) params.put("keyword", keyword.trim());
        if (category != null && !category.trim().isEmpty()) params.put("category", category.trim());
        if (status != null && !status.trim().isEmpty()) params.put("status", status.trim());
        if (publisherId != null && !publisherId.trim().isEmpty()) params.put("publisherId", publisherId.trim());
        if (orderBy != null && !orderBy.trim().isEmpty()) params.put("orderBy", orderBy.trim());

        List<DataAgent> list = agentMarketDao.findPage(params);
        // 列表同样下发 maskedKey：key 只在服务端使用，绝不出现在列表响应里
        if (list != null) {
            for (DataAgent agent : list) {
                maskAgentSecret(agent);
            }
        }
        return new PageResult<>(list, agentMarketDao.countPage(params), pn, ps);
    }

    /**
     * 出参脱敏：把智能体携带的 Dify 密钥换成可识别前缀 + 星号，并回填 chatEnabled。
     *
     * <p>★ 只在「查到了明文密钥」时才改写 chatEnabled：列表 / 收藏的 SQL 本身就<b>不查</b>
     * DIFY_APP_KEY，而是用 CASE 派生 chatEnabled。若无条件按 setDifyAppKey 是否为 null
     * 重算，会把已绑定密钥的智能体统一判成 false，市场里就全变成「暂不支持平台内对话」。</p>
     *
     * <p>仅用于返回给浏览器的对象；内部调用链（chat / update）仍使用完整密钥。</p>
     */
    private void maskAgentSecret(DataAgent agent) {
        if (agent == null) {
            return;
        }
        String key = agent.getDifyAppKey();
        if (key == null || key.trim().isEmpty()) {
            // 未查密钥（列表/收藏）或确实未绑定时，保留 SQL 派生的 chatEnabled
            return;
        }
        agent.setChatEnabled(Boolean.TRUE);
        agent.setDifyAppKey(maskSecret(key));
    }

    /**
     * 查询智能体详情。
     */
    public DataAgent detail(Long id) {
        DataAgent agent = agentMarketDao.findById(id);
        // 详情页不需要、也不应把 Dify 应用密钥（app-xxx）明文返回给浏览器：只留可识别前缀，其余打码。
        // 注意：findById 仍返回完整 key，供 chat / chatBlocking / update 等内部链路使用，这里只改出参。
        maskAgentSecret(agent);
        if (agent != null && (agent.getDifyAppKey() == null || agent.getDifyAppKey().trim().isEmpty())) {
            // 未绑定密钥时显式置 false：前端用 chatEnabled !== false 判断，留 null 会误显示对话区
            agent.setChatEnabled(Boolean.FALSE);
        }
        return agent;
    }

    public Map<String, Object> marketSettings(Long id) {
        DataAgent agent = id == null ? null : agentMarketDao.findById(id);
        if (id != null && (agent == null || !DataAgent.MODE_MARKET_TOOL.equals(agent.getAccessMode()))) {
            throw new IllegalArgumentException("超市应用不存在");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("models", marketToolProfiles.availableModels());
        result.put("settings", marketToolProfiles.read(agent == null ? null : agent.getMarketProfile()));
        return result;
    }

    /**
     * 密钥脱敏：仅保留前 8 位用于识别绑定关系，其余以星号代替。
     * <p>空值直接返回 null，避免调用方不判空时出现 NPE。</p>
     */
    private String maskSecret(String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        String secret = key.trim();
        int keep = Math.min(8, secret.length());
        // 密钥过短时全部打码，避免「保留前 8 位」把整串直接暴露
        return secret.substring(0, keep) + "******";
    }

    /**
     * 校验 Dify 应用密钥（API Key 模式）。
     *
     * <p>注册/编辑时强制校验：没有可用密钥的智能体会在列表里可点、点开却不能对话，
     * 属于「看似上架实则不可用」，因此在入口处 fail-fast。</p>
     *
     * @param appKey 用户提交的 Dify 应用密钥（app-xxx）
     * @return 去除首尾空白后的密钥
     */
    private String requireValidAppKey(String appKey) {
        String key = appKey == null ? "" : appKey.trim();
        if (key.isEmpty()) {
            throw new RuntimeException("请填写 Dify 应用密钥（appKey），否则该智能体无法对话");
        }
        // 编辑场景下详情接口返回的是脱敏值（app-xxxx******），误提交会把打码串写进库，必须拦截
        if (key.contains("*")) {
            throw new RuntimeException("检测到脱敏后的密钥，请重新输入完整的 Dify 应用密钥");
        }
        if (!key.startsWith("app-")) {
            throw new RuntimeException("Dify 应用密钥格式不正确：应以 app- 开头");
        }
        if (key.length() < 16) {
            throw new RuntimeException("Dify 应用密钥长度过短，请确认已完整复制");
        }
        return key;
    }

    /**
     * 规范化 Dify 服务地址：去空格、补协议、去尾部斜杠。
     *
     * <p>少了协议或带了尾斜杠都会导致 {@link DifyService} 拼出非法 URL，
     * 因此在入库前统一成 {@code http(s)://host[/path]} 形式。</p>
     *
     * @param baseUrl 用户填写的地址，可为空（为空表示回退全局配置）
     * @return 规范化后的地址；入参为空时返回 null
     */
    private String normalizeBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            // 为空表示沿用全局 dify.base-url，由 DifyService 兜底解析
            return null;
        }
        String url = baseUrl.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            // 内网 docker 部署多为 http，补 https 会让本地部署直接连不上
            url = "http://" + url;
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.length() <= "http://".length()) {
            throw new RuntimeException("Dify 服务地址不正确：" + baseUrl);
        }
        return url;
    }

    /**
     * 发布人姓名解析。
     *
     * <p>内网部署时前端常常拿不到用户姓名（SDK 只返回用户 ID），请求头里没有 X-User-Name，
     * 之前会把 ID 直接写进 PUBLISHER_NAME，报表「发布人」列因此不可读。这里改为：
     * 姓名缺失或等于 ID 时，按 publisherId 反查平台用户表补全。</p>
     *
     * @param publisherId  发布人 ID（通常为当前登录用户）
     * @param providedName 请求头带来的姓名，可为空
     * @return 可读姓名；平台也查不到时退回 ID（保证不为空）
     */
    private String resolvePublisherName(String publisherId, String providedName) {
        String name = providedName == null ? "" : providedName.trim();
        if (!name.isEmpty() && !name.equals(publisherId)) {
            return name;
        }
        try {
            String resolved = agentOrgResolver.displayNameOf(publisherId);
            if (resolved != null && !resolved.trim().isEmpty()) {
                return resolved.trim();
            }
        } catch (Exception e) {
            log.warn("[agent-market] 发布人姓名解析失败，回退为原值：publisherId={}", publisherId, e);
        }
        return name.isEmpty() ? null : name;
    }

    /**
     * 规范化应用模式：只接受已支持的取值，空值默认平台内对话。
     */
    private String resolveAccessMode(String accessMode) {
        if (accessMode == null || accessMode.trim().isEmpty()) {
            return DataAgent.MODE_EMBED_CHAT;
        }
        String mode = accessMode.trim().toUpperCase();
        if (DataAgent.MODE_EXTERNAL_BROWSER.equals(mode)
                || DataAgent.MODE_NEW_TAB.equals(mode)
                || DataAgent.MODE_PORTAL_TAB.equals(mode)
                || DataAgent.MODE_MARKET_TOOL.equals(mode)
                || DataAgent.MODE_EMBED_CHAT.equals(mode)) {
            return mode;
        }
        throw new RuntimeException("不支持的应用模式：" + accessMode);
    }

    /**
     * 可空的 Dify 密钥校验：不填不报错；填了就必须是完整、未脱敏的 app-xxx。
     *
     * <p>与「必填」版本的差别：允许留空——平台内对话模式在没密钥时会给出明确提示，
     * 而不是在新增时直接卡住（访问配置均不必填）。</p>
     */
    private String optionalValidAppKey(String appKey) {
        if (appKey == null || appKey.trim().isEmpty()) {
            return null;
        }
        return requireValidAppKey(appKey);
    }

    /**
     * 智能体访问地址：空值返回 null；非空时补协议（默认 http）并去掉尾斜杠。
     */
    private String normalizeAgentUrl(String agentUrl) {
        if (agentUrl == null || agentUrl.trim().isEmpty()) {
            return null;
        }
        String url = agentUrl.trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.length() <= "http://".length()) {
            throw new RuntimeException("智能体访问地址不正确：" + agentUrl);
        }
        return url;
    }

    /** 校验 IdP 客户端 ID 的格式，并将空字符串保存为无免密绑定。 */
    private String marketClientId(String value) {
        String client = value == null ? "" : value.trim();
        if (client.isEmpty()) {
            return null;
        }
        if (!client.matches("[A-Za-z0-9_.-]{1,128}")) {
            throw new IllegalArgumentException("CPS 免密客户端 ID 格式不正确");
        }
        return client;
    }

    /** 门户菜单直接使用 Vue Router 路径，保留路径尾斜杠、查询参数和锚点。 */
    private String portalPath(String value) {
        String path = value == null ? "" : value.trim();
        if (path.startsWith("/") && !path.startsWith("//") && path.length() <= 500) {
            try {
                java.net.URI uri = java.net.URI.create(path);
                if (uri.getRawPath().length() > 1) {
                    return path;
                }
            } catch (IllegalArgumentException ignored) {
                // 统一提示菜单路径的填写方式。
            }
        }
        throw new IllegalArgumentException("请填写门户菜单路径，例如 /caidan");
    }

    /** 保存可由浏览器访问的应用入口，保留调用方填写的路径、查询参数和尾斜杠。 */
    private String marketUrl(String value) {
        String url = value == null ? "" : value.trim();
        try {
            java.net.URI uri = java.net.URI.create(url);
            boolean supportedScheme = "http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme());
            if (url.length() <= 500 && uri.getHost() != null && uri.getUserInfo() == null && supportedScheme) {
                return url;
            }
        } catch (IllegalArgumentException ignored) {
            // 统一返回表单错误。
        }
        throw new IllegalArgumentException("请填写有效的 HTTP 或 HTTPS 访问地址");
    }

    /**
     * 发布智能体。
     */
    public void publish(Long id) {
        agentMarketDao.updateStatus(id, "PUBLISHED");
        log.info("智能体已发布：id={}", id);
    }

    /**
     * 下架智能体。
     */
    public void offline(Long id) {
        agentMarketDao.updateStatus(id, "OFFLINE");
        log.info("智能体已下架：id={}", id);
    }

    /**
     * 编辑智能体（更新基础信息与 Dify 绑定），不改变发布人。
     *
     * @param id         智能体 ID
     * @param operatorId 操作人（用于 UPDATE_BY）
     * @param request    编辑入参
     */
    public void update(Long id, String operatorId, AgentRegisterRequest request) {
        DataAgent existing = agentMarketDao.findById(id);
        if (existing == null) {
            throw new RuntimeException("智能体不存在：id=" + id);
        }
        if (request.getAgentName() == null || request.getAgentName().trim().isEmpty()) {
            throw new RuntimeException("智能体名称不能为空");
        }
        existing.setAgentName(request.getAgentName());
        existing.setCategory(request.getCategory());
        existing.setDescription(request.getDescription());
        existing.setAvatarUrl(request.getAvatarUrl());
        if (request.getVersion() != null && !request.getVersion().trim().isEmpty()) {
            existing.setVersion(request.getVersion());
        }
        // 发布人姓名：编辑请求通常不带该字段，留空时必须保留原值，
        // 否则一次编辑就会把「发布人」列清空（内网反馈的典型现象）
        if (request.getPublisherName() != null && !request.getPublisherName().trim().isEmpty()) {
            existing.setPublisherName(resolvePublisherName(existing.getPublisherId(), request.getPublisherName()));
        }
        existing.setModelProvider(request.getModelProvider());
        // 应用模式：未传则保持原值，避免老前端把模式清空
        if (request.getAccessMode() != null && !request.getAccessMode().trim().isEmpty()) {
            String mode = resolveAccessMode(request.getAccessMode());
            if (DataAgent.MODE_MARKET_TOOL.equals(mode) != DataAgent.MODE_MARKET_TOOL.equals(existing.getAccessMode())) {
                throw new IllegalArgumentException("已有智能体的目录类型无法转换，请新增对应类型");
            }
            existing.setAccessMode(mode);
        }
        // 未传客户端 ID 表示保留绑定，传空字符串表示解除 OIDC 免密绑定。
        if (DataAgent.MODE_MARKET_TOOL.equals(existing.getAccessMode()) && request.getMarketClientId() != null) {
            existing.setMarketClientId(marketClientId(request.getMarketClientId()));
        }
        existing.setMarketProfile(marketToolProfiles.merge(existing.getMarketProfile(),
                DataAgent.MODE_MARKET_TOOL.equals(existing.getAccessMode()) ? request.getMarketSettings() : null,
                request.hasSortNo(), request.getSortNo()));
        // Dify 服务地址沿用注册时的规范化规则，留空时保留原值。
        String normalizedBaseUrl = normalizeBaseUrl(request.getDifyBaseUrl());
        if (normalizedBaseUrl != null) {
            existing.setDifyBaseUrl(normalizedBaseUrl);
        }
        // Dify AppKey：留空表示不修改（编辑时详情返回的是脱敏 key，需避免覆盖真实值）
        if (request.getDifyAppKey() != null && !request.getDifyAppKey().trim().isEmpty()) {
            // 走同一套校验：拦截脱敏串、错误前缀等无效密钥
            existing.setDifyAppKey(requireValidAppKey(request.getDifyAppKey()));
        }
        // 切换到门户页卡时同样检查最终保存的地址。未传地址时沿用原值。
        if (DataAgent.MODE_PORTAL_TAB.equals(existing.getAccessMode())) {
            existing.setAgentUrl(portalPath(request.getAgentUrl() == null ? existing.getAgentUrl() : request.getAgentUrl()));
        } else if (request.getAgentUrl() != null && !request.getAgentUrl().trim().isEmpty()) {
            existing.setAgentUrl(DataAgent.MODE_MARKET_TOOL.equals(existing.getAccessMode())
                    ? marketUrl(request.getAgentUrl()) : normalizeAgentUrl(request.getAgentUrl()));
        }
        // 附件开关：未传（老前端）时保持原值，避免一次编辑把已开启的能力关掉
        if (request.getAllowAttachment() != null) {
            existing.setAllowAttachment(request.getAllowAttachment());
        }
        existing.setSystemPrompt(request.getSystemPrompt());
        existing.setCapabilities(request.getCapabilities());
        existing.setTools(request.getTools());
        existing.setExamples(request.getExamples());
        existing.setUpdateBy(operatorId);
        agentMarketDao.update(existing);
        log.info("智能体已更新：id={}", id);
    }

    /**
     * 删除智能体（物理删除），并级联清理其收藏关系与评分评论。
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        agentFavoriteDao.deleteByAgent(id);
        agentReviewDao.deleteByAgent(id);
        // 人机交互会话随智能体一并逻辑删除，避免删除后历史列表残留「已失效智能体」
        // 表可能尚未随版本升级（V5.6_007）建好：清理失败不能阻断智能体删除本身
        try {
            agentConversationDao.softDeleteByAgent(id);
        } catch (Exception e) {
            log.warn("清理智能体会话失败（可忽略）：agentId={}", id, e);
        }
        agentMarketDao.delete(id);
        log.info("智能体已删除：id={}", id);
    }

    /**
     * 收藏智能体（幂等：已收藏直接返回）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void favorite(Long id, String userId) {
        if (agentFavoriteDao.exists(id, userId) > 0) {
            return;
        }
        agentFavoriteDao.insert(id, userId);
        agentMarketDao.increaseFavoriteCount(id);
        // 漏斗终点：收藏（代表「用得好、愿意留下」）
        agentAnalyticsService.record(avicit.form.agentmarket.entity.AgentEvent.TYPE_FAVORITE,
                id, null, userId, null, null, null, null);
        log.info("收藏智能体：id={}, user={}", id, userId);
    }

    /**
     * 取消收藏智能体（幂等：未收藏直接返回）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfavorite(Long id, String userId) {
        if (agentFavoriteDao.exists(id, userId) == 0) {
            return;
        }
        agentFavoriteDao.delete(id, userId);
        agentMarketDao.decreaseFavoriteCount(id);
        log.info("取消收藏智能体：id={}, user={}", id, userId);
    }

    /**
     * 是否已收藏。
     */
    public boolean isFavorite(Long id, String userId) {
        return agentFavoriteDao.exists(id, userId) > 0;
    }

    /**
     * 我的收藏列表。
     */
    public List<DataAgent> myFavorites(String userId) {
        List<DataAgent> list = agentFavoriteDao.findAgentsByUser(userId);
        if (list != null) {
            for (DataAgent agent : list) {
                maskAgentSecret(agent);
            }
        }
        return list;
    }

    /**
     * 提交评分评论（1~5 星 + 可选评论），并同步重算智能体平均分与评分人数。
     *
     * @param id             智能体 ID
     * @param userId         评价人 ID（请求头 X-User-Id，调用方已保证非空且非 anonymous）
     * @param headerUserName 评价人姓名（请求头 X-User-Name，优先于请求体，防冒名）
     * @param request        评分评论入参
     */
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, String userId, String headerUserName, AgentReviewRequest request) {
        DataAgent agent = agentMarketDao.findById(id);
        if (agent == null) {
            throw new RuntimeException("智能体不存在：id=" + id);
        }
        // 回复校验：父评论须存在且属于同一智能体
        boolean isReply = request.getParentId() != null;
        if (isReply) {
            AgentReview parent = agentReviewDao.findById(request.getParentId());
            if (parent == null || !id.equals(parent.getAgentId())) {
                throw new RuntimeException("父评论不存在或不属于该智能体");
            }
        }
        AgentReview review = new AgentReview();
        review.setAgentId(id);
        review.setUserId(userId);
        // 姓名以服务端收到的 X-User-Name（真实登录人）为准；
        // 请求体里的 userName 只在该头缺失时兜底，避免前端随意传值造成冒名。
        String realName = (headerUserName == null || headerUserName.trim().isEmpty())
                ? (request.getUserName() == null || request.getUserName().trim().isEmpty() ? userId : request.getUserName().trim())
                : headerUserName.trim();
        review.setUserName(realName);
        review.setRating(request.getRating() == null ? 0 : request.getRating());
        review.setContent(request.getContent());
        review.setParentId(request.getParentId());
        review.setReplyTo(request.getReplyTo());
        review.setReplyToUserName(request.getReplyToUserName());
        agentReviewDao.insert(review);
        agentAnalyticsService.record(avicit.form.agentmarket.entity.AgentEvent.TYPE_REVIEW,
                id, agent.getAgentName(), userId, realName, null, review.getId(),
                "{\"rating\":" + review.getRating() + "}");
        // 仅顶级评分评论参与平均分重算（回复不影响评分）
        if (!isReply && request.getRating() != null) {
            agentMarketDao.refreshRating(id);
        }
        log.info("智能体评论：id={}, user={}, parentId={}, replyTo={}, rating={}", id, userId, request.getParentId(), request.getReplyTo(), request.getRating());
    }

    /**
     * 分页查询某智能体的顶级评论列表（按交互数降序、评价时间倒序）。
     * <p>每条评论携带 replyCount（直接回复数）；total 为顶级评论总数，前端按 TOP10 分页加载。</p>
     */
    public PageResult<AgentReview> listReviews(Long id, int pageNum, int pageSize) {
        int pn = Math.max(pageNum, 1);
        int ps = Math.max(pageSize, 1);
        int offset = (pn - 1) * ps;
        return new PageResult<>(agentReviewDao.findPage(id, offset, ps),
                agentReviewDao.countTopByAgent(id), pn, ps);
    }

    /**
     * 查询某顶级评论的回复列表（按时间升序）。
     */
    public List<AgentReview> listReplies(Long id, Long parentId) {
        return agentReviewDao.findReplies(parentId);
    }

    /**
     * 使用智能体（流式对话）：携带该智能体绑定的 appKey/baseUrl 转发到 Dify。
     *
     * @param id       智能体 ID
     * @param question 用户问题
     * @param response HTTP 响应（SSE 流式输出）
     */
    public void chat(Long id, String question, String userId, String userName, HttpServletResponse response) {
        long start = System.currentTimeMillis();
        DataAgent agent = agentMarketDao.findById(id);
        if (agent == null) {
            recordInvoke(id, null, userId, userName, AgentInvokeLog.CHANNEL_CHAT, false,
                    System.currentTimeMillis() - start, "智能体不存在：id=" + id);
            throw new RuntimeException("智能体不存在：id=" + id);
        }
        if (agent.getAccessMode() != null && !DataAgent.MODE_EMBED_CHAT.equals(agent.getAccessMode())) {
            String msg = "该智能体配置为外部打开模式，请在智能体市场点击「打开」使用";
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_CHAT, false,
                    System.currentTimeMillis() - start, msg);
            throw new RuntimeException(msg);
        }
        if (agent.getDifyAppKey() == null || agent.getDifyAppKey().trim().isEmpty()) {
            String msg = "该智能体未绑定 Dify 应用（缺少 appKey）";
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_CHAT, false,
                    System.currentTimeMillis() - start, msg);
            throw new RuntimeException(msg);
        }
        // 使用次数 +1（记录运营数据）
        try {
            agentMarketDao.increaseUseCount(id);
        } catch (Exception e) {
            log.warn("智能体使用次数统计失败：id={}", id, e);
        }
        try {
            difyService.streamChat(agent.getDifyAppKey(), agent.getDifyBaseUrl(), question, response);
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_CHAT, true,
                    System.currentTimeMillis() - start, null);
        } catch (Exception e) {
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_CHAT, false,
                    System.currentTimeMillis() - start, e.getMessage());
            throw e instanceof RuntimeException ? (RuntimeException) e : new RuntimeException(e);
        }
    }

    /**
     * 使用智能体（阻塞模式）：携带该智能体绑定的 appKey/baseUrl 调用 Dify，返回完整结果。
     *
     * @param id       智能体 ID
     * @param question 用户问题
     * @return Dify 返回的 { answer, actions }
     */
    public Map<String, Object> chatBlocking(Long id, String question, String userId, String userName) {
        long start = System.currentTimeMillis();
        DataAgent agent = agentMarketDao.findById(id);
        if (agent == null) {
            recordInvoke(id, null, userId, userName, AgentInvokeLog.CHANNEL_BLOCKING, false,
                    System.currentTimeMillis() - start, "智能体不存在：id=" + id);
            throw new RuntimeException("智能体不存在：id=" + id);
        }
        if (agent.getAccessMode() != null && !DataAgent.MODE_EMBED_CHAT.equals(agent.getAccessMode())) {
            String msg = "该智能体配置为外部打开模式，不支持平台内对话";
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_BLOCKING, false,
                    System.currentTimeMillis() - start, msg);
            throw new RuntimeException(msg);
        }
        if (agent.getDifyAppKey() == null || agent.getDifyAppKey().trim().isEmpty()) {
            String msg = "该智能体未绑定 Dify 应用（缺少 appKey）";
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_BLOCKING, false,
                    System.currentTimeMillis() - start, msg);
            throw new RuntimeException(msg);
        }
        try {
            agentMarketDao.increaseUseCount(id);
        } catch (Exception e) {
            log.warn("智能体使用次数统计失败：id={}", id, e);
        }
        try {
            Map<String, Object> result = difyService.chatBlocking(agent.getDifyAppKey(), agent.getDifyBaseUrl(), question);
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_BLOCKING, true,
                    System.currentTimeMillis() - start, null);
            return result;
        } catch (Exception e) {
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_BLOCKING, false,
                    System.currentTimeMillis() - start, e.getMessage());
            throw e instanceof RuntimeException ? (RuntimeException) e : new RuntimeException(e);
        }
    }

    /**
     * 记录智能体使用次数（用户通过 iframe 打开智能体使用时调用）。
     * <p>地址模式下不再走 chat 接口，使用次数在此处补计。</p>
     */
    public void recordUse(Long id, String userId, String userName) {
        long start = System.currentTimeMillis();
        DataAgent agent = agentMarketDao.findById(id);
        if (agent == null) {
            recordInvoke(id, null, userId, userName, AgentInvokeLog.CHANNEL_IFRAME, false,
                    System.currentTimeMillis() - start, "智能体不存在：id=" + id);
            throw new RuntimeException("智能体不存在：id=" + id);
        }
        try {
            agentMarketDao.increaseUseCount(id);
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_IFRAME, true,
                    System.currentTimeMillis() - start, null);
            // 地址模式打开（不计入对话漏斗的"发起对话"，单独作为渠道行为）
            agentAnalyticsService.record(avicit.form.agentmarket.entity.AgentEvent.TYPE_IFRAME_OPEN,
                    id, agent.getAgentName(), userId, userName, null, null, null);
        } catch (Exception e) {
            log.warn("智能体使用次数统计失败：id={}", id, e);
            recordInvoke(id, agent.getAgentName(), userId, userName, AgentInvokeLog.CHANNEL_IFRAME, false,
                    System.currentTimeMillis() - start, e.getMessage());
        }
    }

    /**
     * 用量看板（仅管理端）：概览 KPI + 趋势 + 失败归因 + 智能体健康分 + 多轮深度
     * + Top 用户 + 渠道 + 时段分布 + 最近失败。
     *
     * <p>★ 口径：默认剔除 IFRAME —— 它只是「打开了第三方页面」的计数（实测 12 次、平均 32ms），
     * 计入会把对话成功率从 57.9% 虚抬到 74.2%，看板会给出错误结论。</p>
     *
     * @param days      近 N 天（startDate 为空时生效）
     * @param startDate 起始日 yyyy-MM-dd，可空
     * @param endDate   结束日 yyyy-MM-dd，可空（默认今天）
     * @param agentId   智能体过滤，可空
     * @param channel   渠道过滤 CHAT/BLOCKING/IFRAME，可空
     * @param status    结果过滤 SUCCESS/FAIL，可空
     */
    public Map<String, Object> stats(int days, String startDate, String endDate, Long agentId,
                                     String channel, String status, String deptId) {
        Map<String, Object> params = buildStatsParams(days, startDate, endDate, agentId, channel, status, deptId);
        LocalDate start = LocalDate.parse(String.valueOf(params.get("startDate")));
        LocalDate end = LocalDate.parse(String.valueOf(params.get("endDate")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("range", rangeInfo(start, end));
        result.put("scope", scopeInfo(params));

        // ---- KPI ----
        Map<String, Object> overview = new LinkedHashMap<>();
        Map<String, Object> raw = agentInvokeLogDao.overview(params);
        if (raw != null) {
            overview.putAll(raw);
        }
        long total = num(overview.get("total"));
        long success = num(overview.get("successCount"));
        long fail = num(overview.get("failCount"));
        overview.put("successRate", total > 0 ? round1(success * 100.0 / total) : 0);
        overview.put("failRate", total > 0 ? round1(fail * 100.0 / total) : 0);
        overview.put("iframeCount", agentInvokeLogDao.iframeCount(params));
        result.put("overview", overview);

        // ---- 趋势（补齐空白日期，避免折线断裂） ----
        List<Map<String, Object>> trend = fillTrend(start, end, agentInvokeLogDao.dailyTrend(params));
        result.put("trend", trend);

        // ---- 失败归因（区分平台故障 / 业务失败） ----
        List<Map<String, Object>> failCategories = decorateFailCategories(agentInvokeLogDao.failCategories(params));
        result.put("failCategories", failCategories);

        // ---- 智能体健康分 ----
        List<Map<String, Object>> agents = decorateAgentHealth(agentInvokeLogDao.agentHealth(params));
        result.put("agents", agents);

        // ---- 三期：日汇总 / 漏斗 / 留存 / 预测 / 告警 ----
        try {
            // 进看板时顺带补齐缺的日汇总（幂等，最多回补 31 天），不阻塞主流程
            agentAnalyticsService.rollupIfNeeded();
        } catch (Exception e) {
            log.warn("日汇总补算失败（不影响看板）", e);
        }
        List<Map<String, Object>> idleAgents = agentAnalyticsService.idleAgents(params);
        result.put("funnel", agentAnalyticsService.funnel(params));
        result.put("retention", agentAnalyticsService.retention(params));
        result.put("forecast", agentAnalyticsService.forecast(trend, 7));
        result.put("alerts", agentAnalyticsService.alerts(agents, failCategories, idleAgents));
        result.put("idleAgents", idleAgents);

        // ---- 多轮深度 ----
        result.put("conversationDepth", buildDepth(params));

        // ---- 单位维度（下钻入口）与 时段热力图 ----
        result.put("byDept", agentInvokeLogDao.byDept(params));
        result.put("heatmap", agentInvokeLogDao.heatmap(params));

        // ---- 其他分布 ----
        Map<String, Object> topParams = new HashMap<>(params);
        topParams.put("limit", 10);
        result.put("topUsers", agentInvokeLogDao.topUsers(topParams));
        result.put("channels", agentInvokeLogDao.channelDist(params));
        result.put("hourly", agentInvokeLogDao.hourlyDist(params));
        result.put("recentFails", agentInvokeLogDao.recentFails(topParams));
        return result;
    }

    /**
     * 看板明细表分页（仅管理端）。
     */
    public Map<String, Object> statsRecords(int pageNum, int pageSize, String startDate, String endDate,
                                            Long agentId, String channel, String status, String deptId) {
        int pn = Math.max(pageNum, 1);
        int ps = Math.min(Math.max(pageSize, 1), 200);
        Map<String, Object> params = buildStatsParams(0, startDate, endDate, agentId, channel, status, deptId);
        params.put("offset", (pn - 1) * ps);
        params.put("limit", ps);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", agentInvokeLogDao.records(params));
        result.put("total", agentInvokeLogDao.countRecords(params));
        result.put("pageNum", pn);
        result.put("pageSize", ps);
        return result;
    }

    /**
     * 看板明细导出（仅管理端，最多 5000 条；文件由前端生成 CSV）。
     */
    public List<Map<String, Object>> statsExport(String startDate, String endDate, Long agentId,
                                                 String channel, String status, String deptId) {
        return agentInvokeLogDao.exportRecords(
                buildStatsParams(0, startDate, endDate, agentId, channel, status, deptId));
    }

    /** 统一组装看板查询参数（日期解析、倒挂纠正、空串转 null） */
    private Map<String, Object> buildStatsParams(int days, String startDate, String endDate, Long agentId,
                                                 String channel, String status, String deptId) {
        LocalDate end = parseDate(endDate, LocalDate.now());
        LocalDate start;
        if (startDate != null && !startDate.trim().isEmpty()) {
            start = parseDate(startDate, end.minusDays(6));
        } else {
            int span = days <= 0 ? 7 : Math.min(days, 366);
            start = end.minusDays(span - 1L);
        }
        if (start.isAfter(end)) {
            // 前端传反了不报错，按「交换」处理，避免看板直接空白
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        Map<String, Object> params = new HashMap<>();
        params.put("startDate", start.toString());
        params.put("endDate", end.toString());
        params.put("agentId", agentId);
        params.put("channel", trimToNull(channel));
        params.put("status", trimToNull(status));
        params.put("deptId", trimToNull(deptId));
        params.put("excludeIframe", Boolean.TRUE);
        return params;
    }

    private LocalDate parseDate(String text, LocalDate fallback) {
        if (text == null || text.trim().isEmpty()) {
            return fallback;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private Map<String, Object> rangeInfo(LocalDate start, LocalDate end) {
        Map<String, Object> range = new LinkedHashMap<>();
        range.put("startDate", start.toString());
        range.put("endDate", end.toString());
        range.put("days", (int) (end.toEpochDay() - start.toEpochDay() + 1));
        return range;
    }

    private Map<String, Object> scopeInfo(Map<String, Object> params) {
        Map<String, Object> scope = new LinkedHashMap<>();
        scope.put("excludeIframe", Boolean.TRUE);
        scope.put("channel", params.get("channel"));
        scope.put("status", params.get("status"));
        scope.put("deptId", params.get("deptId"));
        // 口径提示：前端直接展示，避免管理员把「打开页面」误读成「对话次数」
        scope.put("note", "对话口径已剔除 IFRAME 打开事件，打开次数单独展示");
        return scope;
    }

    /** 补零：返回区间内每天一行，前端折线不断裂 */
    private List<Map<String, Object>> fillTrend(LocalDate start, LocalDate end, List<Map<String, Object>> rows) {
        Map<String, Map<String, Object>> byDay = new HashMap<>();
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                byDay.put(String.valueOf(row.get("day")), row);
            }
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            String key = d.toString();
            Map<String, Object> row = byDay.get(key);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", key);
            item.put("day", key.length() > 5 ? key.substring(5) : key);
            long total = row == null ? 0 : num(row.get("total"));
            long success = row == null ? 0 : num(row.get("success"));
            item.put("total", total);
            item.put("success", success);
            item.put("fail", row == null ? 0 : num(row.get("fail")));
            item.put("successRate", total > 0 ? round1(success * 100.0 / total) : 0);
            item.put("avgCostMs", row == null ? 0 : num(row.get("avgCostMs")));
            item.put("p95CostMs", row == null ? 0 : num(row.get("p95CostMs")));
            trend.add(item);
        }
        return trend;
    }

    /** 失败归因：给每类打上「平台故障 / 业务失败」标记，前端分色展示 */
    private List<Map<String, Object>> decorateFailCategories(List<Map<String, Object>> rows) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (rows == null) {
            return list;
        }
        for (Map<String, Object> row : rows) {
            String category = String.valueOf(row.get("category"));
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.put("platform", isPlatformFailure(category));
            item.put("label", categoryText(category));
            list.add(item);
        }
        return list;
    }

    private boolean isPlatformFailure(String category) {
        return "NETWORK".equals(category) || "TIMEOUT".equals(category) || "AUTH".equals(category)
                || "FORBIDDEN".equals(category) || "NOT_FOUND".equals(category)
                || "RATE_LIMIT".equals(category) || "CONFIG_MISSING".equals(category)
                || "EMPTY".equals(category);
    }

    private String categoryText(String category) {
        switch (category) {
            case "NETWORK": return "网络不可达";
            case "TIMEOUT": return "调用超时";
            case "AUTH": return "鉴权失败(401)";
            case "FORBIDDEN": return "无权限(403)";
            case "NOT_FOUND": return "资源不存在(404)";
            case "RATE_LIMIT": return "触发限流(429)";
            case "BAD_REQUEST": return "参数/应用错误(400)";
            case "CONFIG_MISSING": return "未绑定地址或密钥";
            case "EMPTY": return "失败但无错误信息";
            default: return "其他";
        }
    }

    /**
     * 智能体健康分：成功率 50% + 延迟 30% + 满意度 20%。
     *
     * <p>评价数 &lt; 3 时满意度取中性值 0.6，避免一条好评把高风险智能体拉成绿灯。</p>
     */
    private List<Map<String, Object>> decorateAgentHealth(List<Map<String, Object>> rows) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (rows == null) {
            return list;
        }
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            long total = num(row.get("total"));
            long success = num(row.get("success"));
            long p95 = num(row.get("p95CostMs"));
            long reviews = num(row.get("reviewCount"));
            double rating = num(row.get("rating"));

            double successRate = total > 0 ? success * 100.0 / total : 0;
            double latencyScore = 1 - Math.min(p95 / 20000.0, 1.0);
            double ratingScore = reviews >= 3 ? Math.min(rating / 5.0, 1.0) : 0.6;
            double score = 0.5 * (successRate / 100.0) + 0.3 * latencyScore + 0.2 * ratingScore;

            item.put("successRate", round1(successRate));
            item.put("score", Math.round(score * 100));
            item.put("level", score >= 0.8 ? "GOOD" : (score >= 0.6 ? "WATCH" : "RISK"));
            item.put("ratingSampleEnough", reviews >= 3);
            list.add(item);
        }
        list.sort((a, b) -> Long.compare(num(a.get("score")), num(b.get("score"))));
        return list;
    }

    /** 多轮深度：会话数 / 消息数 / 一次即走占比 */
    private Map<String, Object> buildDepth(Map<String, Object> params) {
        Map<String, Object> depthParams = new HashMap<>();
        depthParams.put("startDate", params.get("startDate"));
        depthParams.put("endDate", params.get("endDate"));
        depthParams.put("agentId", params.get("agentId"));

        List<Map<String, Object>> rows = agentConversationDao.depthDist(depthParams);
        List<Map<String, Object>> list = new ArrayList<>();
        long convTotal = 0;
        long msgTotal = 0;
        if (rows != null) {
            for (Map<String, Object> row : rows) {
                Map<String, Object> item = new LinkedHashMap<>(row);
                item.put("label", row.get("bucket"));
                list.add(item);
                convTotal += num(row.get("convCount"));
                msgTotal += num(row.get("msgCount"));
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("buckets", list);
        result.put("convTotal", convTotal);
        result.put("msgTotal", msgTotal);
        result.put("avgMsgs", convTotal > 0 ? round1(msgTotal * 1.0 / convTotal) : 0);
        return result;
    }

    private long num(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Math.round(Double.parseDouble(String.valueOf(value)));
        } catch (Exception e) {
            return 0L;
        }
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String trimToNull(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return text.trim();
    }

    /**
     * 写入一条调用日志（埋点）。
     *
     * <p>★ 度量数据绝不能拖垮业务调用：本方法内部消化所有异常，只告警不抛出。
     * 失败原因截断到 900 字符，避免超长堆栈撑爆 ERROR_MSG 列。</p>
     */
    private void recordInvoke(Long agentId, String agentName, String userId, String userName,
                              String channel, boolean success, long costMs, String errorMsg) {
        recordInvoke(agentId, agentName, userId, userName, channel, success, costMs, errorMsg, null);
    }

    /**
     * 写入调用日志（带会话维度）。
     *
     * @param conversationId 关联会话 ID（可为空）；单位由 {@link AgentOrgResolver} 解析后快照写入
     */
    private void recordInvoke(Long agentId, String agentName, String userId, String userName,
                              String channel, boolean success, long costMs, String errorMsg,
                              Long conversationId) {
        try {
            AgentInvokeLog record = new AgentInvokeLog();
            record.setAgentId(agentId);
            record.setAgentName(agentName);
            record.setUserId(userId);
            record.setUserName(userName);
            record.setConversationId(conversationId);
            // 单位快照：解析失败也不阻断埋点（字段留空，看板归入「未识别单位」）
            AgentOrgResolver.OrgInfo org = agentOrgResolver.resolve(userId);
            record.setDeptId(org.getDeptId());
            record.setDeptName(org.getDeptName());
            record.setUnitCode(org.getUnitCode());
            record.setChannel(channel);
            record.setStatus(success ? AgentInvokeLog.STATUS_SUCCESS : AgentInvokeLog.STATUS_FAIL);
            record.setCostMs(costMs);
            record.setErrorMsg(errorMsg == null ? null
                    : (errorMsg.length() > 900 ? errorMsg.substring(0, 900) : errorMsg));
            agentInvokeLogDao.insert(record);
        } catch (Exception e) {
            log.warn("调用日志写入失败：agentId={}, channel={}", agentId, channel, e);
        }
    }

    /**
     * 查询全部标签（分类），供注册表单与市场筛选使用。
     */
    public List<AgentTag> listTags() {
        return agentTagDao.findAll();
    }

    /**
     * 新增标签（分类）。名称去重，空名/重名抛业务异常。
     */
    public AgentTag addTag(String tagName) {
        String name = tagName == null ? "" : tagName.trim();
        if (name.isEmpty()) {
            throw new RuntimeException("标签名称不能为空");
        }
        if (agentTagDao.countByName(name) > 0) {
            throw new RuntimeException("标签已存在：" + name);
        }
        AgentTag tag = new AgentTag();
        tag.setTagName(name);
        tag.setSort(0);
        agentTagDao.insert(tag);
        log.info("新增标签：id={}, name={}", tag.getId(), name);
        return tag;
    }

    /**
     * 删除标签（分类）。已有智能体仍保留其原分类字符串，不受影响。
     */
    public void deleteTag(Long id) {
        agentTagDao.delete(id);
        log.info("删除标签：id={}", id);
    }

    /**
     * 更新标签（重命名 / 调整排序）。重名校验排除自身。
     */
    public AgentTag updateTag(Long id, String tagName, Integer sort) {
        String name = tagName == null ? "" : tagName.trim();
        if (name.isEmpty()) {
            throw new RuntimeException("标签名称不能为空");
        }
        if (agentTagDao.countByNameExclude(id, name) > 0) {
            throw new RuntimeException("标签已存在：" + name);
        }
        AgentTag tag = new AgentTag();
        tag.setId(id);
        tag.setTagName(name);
        tag.setSort(sort == null ? 0 : sort);
        agentTagDao.update(tag);
        log.info("更新标签：id={}, name={}, sort={}", id, name, tag.getSort());
        return tag;
    }

    /**
     * 生成唯一业务编码。
     */
    private String generateAgentCode() {
        return "AG" + System.currentTimeMillis();
    }
}
