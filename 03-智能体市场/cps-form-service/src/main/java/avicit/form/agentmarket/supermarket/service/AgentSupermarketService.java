package avicit.form.agentmarket.supermarket.service;

import avicit.form.agentmarket.supermarket.config.AgentMarketProperties;
import avicit.form.agentmarket.supermarket.config.AgentMarketProperties.MarketItem;
import avicit.form.agentmarket.supermarket.dto.AgentCapacityDto;
import avicit.form.agentmarket.supermarket.dto.AgentCardDto;
import avicit.form.agentmarket.supermarket.dto.AgentConfirmResponse;
import avicit.form.agentmarket.supermarket.dto.AgentLaunchResponse;
import avicit.form.agentmarket.supermarket.service.AgentUserProfileService.Identity;
import avicit.form.agentmarket.supermarket.util.AgentTicketSigner;
import avicit.platform6.core.context.ThreadContextHelper;
import avicit.platform6.core.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 智能体超市：目录、启动事务、票据签发。
 *
 * <p>免密链路（浏览器全程参与，CPS 后端不主动访问 IdP）：
 * <pre>
 * launch  → 建事务，返回 IdP /sso/begin 地址
 * begin   → IdP 生成 challenge，回跳门户回跳页
 * confirm → 校验事务+会话+state，签发票据（只此一次）
 * redeem  → 浏览器表单 POST 给 IdP
 * finish  → IdP 校验浏览器凭证，建立待授权状态
 * 应用     → 走自己的 OIDC 登录，IdP 静默发码
 * </pre>
 *
 * <p>事务只存会话标识摘要，不存登录凭据；同一事务只能签发一次（synchronized + 状态位）。
 * 当前为进程内存储，要求 cps-form 单实例；多实例部署须换成 Redis 等共享存储。
 *
 * @author cps5-dev
 */
@Service
public class AgentSupermarketService {

    private static final Logger logger = LoggerFactory.getLogger(AgentSupermarketService.class);

    public static final String MODE_DIRECT = "direct";
    public static final String MODE_LOGIN = "login";
    public static final String MODE_SSO = "sso";

    private static final String AUTH_NONE = "none";
    private static final String AUTH_OIDC = "oidc";
    private static final String CF_TTS_PILOT_CLIENT = "cf-tts-pilot";
    private static final String CF_TTS_PILOT_PATH = "/_cf_tts";
    private static final String GATEWAY_CLIENT_PREFIX = "agent-gateway-";
    private static final String GATEWAY_PATH = "/_agent_access";

    private final AgentMarketProperties properties;

    private final AgentMarketCatalog catalog;

    private final AgentUserProfileService userProfileService;

    private final AgentCapacityService capacityService;

    public AgentSupermarketService(
        AgentMarketProperties properties,
        AgentMarketCatalog catalog,
        AgentUserProfileService userProfileService,
        AgentCapacityService capacityService) {
        this.properties = properties;
        this.catalog = catalog;
        this.userProfileService = userProfileService;
        this.capacityService = capacityService;
    }

    /** launchId -> 事务 */
    private final Map<String, Transaction> transactions = new ConcurrentHashMap<>();

    private static class Transaction {
        final String sessionHash;
        final String loginName;
        final String clientId;
        final String agentCode;
        final String gatewayBase;
        final String state;
        final long expireAt;
        boolean signed;

        Transaction(String sessionHash, String loginName, String clientId, String agentCode,
                    String gatewayBase, String state, long expireAt) {
            this.sessionHash = sessionHash;
            this.loginName = loginName;
            this.clientId = clientId;
            this.agentCode = agentCode;
            this.gatewayBase = gatewayBase;
            this.state = state;
            this.expireAt = expireAt;
        }
    }

    /**
     * 目录：只返回上架卡片，并按当前配置计算展示模式。
     */
    public List<AgentCardDto> listCards() {
        List<AgentCardDto> result = new ArrayList<>();
        for (MarketItem item : catalog.listPublished()) {
            if (!item.isEnabled()) {
                continue;
            }
            AgentCardDto dto = new AgentCardDto();
            dto.setCode(item.getCode());
            dto.setName(item.getName());
            dto.setCategory(item.getCategory());
            dto.setDescription(item.getDescription());
            dto.setIcon(item.getIcon());
            dto.setSortNo(item.getSortNo());
            dto.setMode(modeOf(item));
            dto.setNoticeEnabled(item.isNoticeEnabled());
            result.add(dto);
        }
        result.sort(Comparator.comparingInt(AgentCardDto::getSortNo));
        return result;
    }

    /**
     * 启动：共享工具直接给地址；OIDC 应用按开关决定走免密还是普通登录。
     */
    public AgentLaunchResponse launch(String code) {
        MarketItem item = findItem(code);
        if (item == null || !item.isEnabled()) {
            throw new BusinessException("应用暂不可用");
        }
        capacityGuard(item);

        String gatewayBase = gatewayBase(item);
        boolean gateway = !gatewayBase.isEmpty();
        boolean sharedTool = AUTH_NONE.equalsIgnoreCase(item.getAuthType());
        if (gateway && isBlank(properties.getTrustSecret())) {
            throw new BusinessException("应用免密网关未配置签票密钥，请联系管理员");
        }
        if (!gateway && sharedTool && properties.isRequireGatewayForShared()) {
            throw new BusinessException("该应用尚未配置共享网关");
        }
        if (!gateway && sharedTool) {
            return open(item.getEntryUrl());
        }

        if (!gateway && !ssoReady(item)) {
            return open(fallbackUrl(item));
        }

        String loginName = ThreadContextHelper.getUserLoginName();
        if (isBlank(loginName)) {
            throw new BusinessException("登录状态已失效，请重新登录后再试");
        }

        if (!gateway && "direct".equalsIgnoreCase(properties.getSsoMode())) {
            return launchDirect(item, code, loginName);
        }
        return beginLaunch(item, code, loginName, gatewayBase);
    }

    private AgentLaunchResponse launchDirect(MarketItem item, String code, String loginName) {
        Identity identity = userProfileService.require(loginName);
        String launchId = random();
        String ticket = sign(identity, item.getClientId(), launchId, "");
        AgentLaunchResponse response = open(idpUrl("/sso/direct") + "?ticket=" + encode(ticket));
        response.setLaunchId(launchId);
        response.setClientId(item.getClientId());
        logger.info("直达模式已签票: code={}, clientId={}, loginName={}",
                code, item.getClientId(), loginName);
        return response;
    }

    private AgentLaunchResponse beginLaunch(MarketItem item, String code, String loginName, String gatewayBase) {
        // begin→confirm 模式需要把事务绑到浏览器，因此要一个稳定的会话标识
        String sessionKey = sessionKey();
        if (isBlank(sessionKey)) {
            throw new BusinessException("登录状态已失效，请重新登录后再试");
        }

        sweepExpired();
        String launchId = random();
        String state = random();
        boolean gateway = !gatewayBase.isEmpty();
        String clientId = gateway ? gatewayClientId(item) : item.getClientId();
        String beginUrl = gateway ? gatewayBase + "/begin" : idpUrl("/sso/begin");
        long expireAt = System.currentTimeMillis() / 1000L + properties.getTransactionTtlSeconds();
        transactions.put(launchId,
                new Transaction(sha256(sessionKey), loginName.trim(), clientId, item.getCode(), gatewayBase,
                        state, expireAt));

        AgentLaunchResponse resp = new AgentLaunchResponse();
        resp.setAction(AgentLaunchResponse.ACTION_BEGIN);
        resp.setLaunchId(launchId);
        resp.setState(state);
        resp.setClientId(clientId);
        resp.setUrl(beginUrl + "?launch_id=" + encode(launchId)
                + "&state=" + encode(state) + "&client_id=" + encode(clientId));
        logger.info("智能体启动事务已建立: code={}, loginName={}", code, loginName);
        return resp;
    }

    private AgentLaunchResponse open(String url) {
        AgentLaunchResponse response = new AgentLaunchResponse();
        response.setAction(AgentLaunchResponse.ACTION_OPEN);
        response.setUrl(url);
        return response;
    }

    /**
     * 确认并签发：重新核对会话与用户，事务只能签发一次。
     */
    public AgentConfirmResponse confirm(String launchId, String state, String challenge) {
        if (isBlank(launchId) || isBlank(state) || isBlank(challenge)) {
            throw new BusinessException("请从超市重新打开");
        }
        Transaction txn = transactions.get(launchId);
        if (txn == null || txn.expireAt < System.currentTimeMillis() / 1000L) {
            transactions.remove(launchId);
            throw new BusinessException("请从超市重新打开");
        }
        if (!txn.state.equals(state)) {
            throw new BusinessException("请从超市重新打开");
        }
        boolean gateway = !txn.gatewayBase.isEmpty();
        MarketItem item = findItem(txn.agentCode);
        if (item == null || !txn.gatewayBase.equals(gatewayBase(item))
                || (gateway ? !txn.clientId.equals(gatewayClientId(item))
                            : !ssoReady(item) || !txn.clientId.equals(item.getClientId()))) {
            transactions.remove(launchId, txn);
            throw new BusinessException("应用暂不可用");
        }

        String sessionKey = sessionKey();
        String loginName = ThreadContextHelper.getUserLoginName();
        if (isBlank(sessionKey) || isBlank(loginName)
                || !txn.sessionHash.equals(sha256(sessionKey))
                || !txn.loginName.equals(loginName.trim())) {
            transactions.remove(launchId);
            throw new BusinessException("登录状态已变化，请从超市重新打开");
        }

        synchronized (txn) {
            if (txn.signed) {
                throw new BusinessException("本次登录已提交，请从超市重新打开");
            }
            txn.signed = true;
        }
        transactions.remove(launchId);

        Identity identity = userProfileService.require(txn.loginName);
        String ticket = sign(identity, txn.clientId, launchId, challenge);

        AgentConfirmResponse resp = new AgentConfirmResponse();
        resp.setAction(AgentConfirmResponse.ACTION_POST);
        resp.setUrl(gateway ? txn.gatewayBase + "/redeem" : idpUrl("/sso/redeem"));
        resp.setTicket(ticket);
        logger.info("已签发免密票据: clientId={}", txn.clientId);
        return resp;
    }

    /**
     * 启动前看一眼运行状态。
     *
     * <p>默认只做提示不拦截（enforce=false），因为「满」的判断依赖模型指标，
     * 指标断了宁可放进去也不要误拦人。运营确认口径稳定后再把 enforce 打开。
     */
    private void capacityGuard(MarketItem item) {
        if (!item.isMonitorEnabled()) {
            return;
        }
        AgentCapacityDto state = capacityService.get(item.getCode());
        if (state == null || !state.isBlocked()) {
            return;
        }
        if (AgentCapacityDto.STATE_OFFLINE.equals(state.getState())) {
            throw new BusinessException("该应用当前未响应，请联系管理员");
        }
        throw new BusinessException(state.getReason() + "，请稍后再试");
    }

    private String modeOf(MarketItem item) {
        if (!properties.gatewayOrigin(item).isEmpty()) {
            return MODE_SSO;
        }
        if (AUTH_NONE.equalsIgnoreCase(item.getAuthType())) {
            return MODE_DIRECT;
        }
        return ssoReady(item) ? MODE_SSO : MODE_LOGIN;
    }

    private String gatewayBase(MarketItem item) {
        String origin = properties.gatewayOrigin(item);
        if (origin.isEmpty()) {
            return "";
        }
        return origin + (properties.isLegacyCfTtsGateway(item) ? CF_TTS_PILOT_PATH : GATEWAY_PATH);
    }

    private String gatewayClientId(MarketItem item) {
        return properties.isLegacyCfTtsGateway(item)
                ? CF_TTS_PILOT_CLIENT : GATEWAY_CLIENT_PREFIX + item.getCode();
    }

    /** 检查平台发起免密所需的本地参数，客户端注册和回调由 CPS 身份服务校验。 */
    private boolean ssoReady(MarketItem item) {
        return AUTH_OIDC.equalsIgnoreCase(item.getAuthType())
                && item.isSsoEnabled()
                && !isBlank(properties.getTrustSecret())
                && !isBlank(properties.getIdpBaseUrl())
                && !isBlank(item.getClientId());
    }

    private String fallbackUrl(MarketItem item) {
        return isBlank(item.getFallbackUrl()) ? item.getEntryUrl() : item.getFallbackUrl();
    }

    private MarketItem findItem(String code) {
        if (isBlank(code)) {
            return null;
        }
        return catalog.findPublished(code.trim());
    }

    private String sign(Identity identity, String clientId, String launchId, String challenge) {
        return AgentTicketSigner.sign(
                properties.getTrustSecret(), properties.getCpsIssuer(), properties.getAudience(),
                identity.getLoginName(), clientId, launchId, challenge,
                properties.getTicketTtlSeconds(), identity.getName(), identity.getEmail(), identity.getNo());
    }

    private void sweepExpired() {
        long now = System.currentTimeMillis() / 1000L;
        for (Map.Entry<String, Transaction> e : transactions.entrySet()) {
            if (e.getValue().expireAt < now) {
                transactions.remove(e.getKey());
            }
        }
    }

    private String idpUrl(String path) {
        String base = properties.getIdpBaseUrl() == null ? "" : properties.getIdpBaseUrl().trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    private static String random() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 稳定的会话标识，用于把 begin 事务绑定到当前浏览器。
     *
     * <p>取值顺序：sessionId → 平台令牌。平台 shiro 的 TokenFilter 只写
     * userId / userLoginName / token，不写 sessionId，所以必须能退化到 token；
     * 两者都拿不到才判定为未登录。<b>不要用登录名兜底</b>——同一用户的不同浏览器
     * 会拿到同一个标识，事务绑定就失去意义了。
     */
    private String sessionKey() {
        String sid = ThreadContextHelper.getSessionId();
        if (!isBlank(sid)) {
            return sid;
        }
        String token = ThreadContextHelper.getToken();
        return isBlank(token) ? null : token;
    }

    private static String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("会话摘要计算失败", e);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String encode(String text) {
        try {
            return URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("URL 编码失败", e);
        }
    }
}
