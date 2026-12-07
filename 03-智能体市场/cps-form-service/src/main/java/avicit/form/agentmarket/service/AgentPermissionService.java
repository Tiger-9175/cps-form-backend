package avicit.form.agentmarket.service;

import avicit.platform6.api.app.dto.AppMenuDTO;
import avicit.platform6.api.app.dto.UserPermissionVO;
import avicit.platform6.api.sysuser.dto.SysRole;
import avicit.platform6.core.context.ThreadContextHelper;
import avicit.platform6.core.exception.BusinessException;
import avicit.platform6.core.rest.msg.ResponseMsg;
import avicit.platform6.core.restclient.RestClient;
import avicit.platform6.core.restclient.RestClientUtils;
import org.springframework.core.ParameterizedTypeReference;
import avicit.platform6.api.system.SysRoleClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 智能体市场权限判定：按【当前用户】在平台中的角色判断是否有管理权限。
 *
 * <p>取代原先只看请求头 {@code X-Platform: admin} 的二值判定（与具体用户无关、
 * 且客户端可伪造）。现在同一套接口下：黄俊虎（AIGC 角色）= 管理员，
 * 孙曼琳（一般用户角色）= 普通用户，即便两者从同一个门户入口进入。</p>
 *
 * <p>判定顺序：</p>
 * <ol>
 *   <li>{@code agentmarket.admin-user-ids} 白名单（应急兜底，平台不可用时仍可运维）；</li>
 *   <li>平台角色：用户的角色 code 命中 {@code agentmarket.admin-role-code}（默认 AIGC）；</li>
 *   <li>平台管理员（{@code isAdministratorByUserId}）；</li>
 *   <li>以上都走不通且平台调用异常 → 回退旧的端判定，避免平台抖动导致管理功能全瘫。</li>
 * </ol>
 *
 * <p>角色查询结果按 userId 缓存 10 分钟，避免每次请求都打平台接口；
 * 角色调整后最长 10 分钟生效，可用 {@link #evict(String)} 立即失效。</p>
 *
 * @author agent-market
 * @since 2026-10-25
 */
// bean 名显式指定：与内网其他项目合并部署时，避免同名类撞 bean 名
@Service("agentPermissionService")
public class AgentPermissionService {

    private static final Logger log = LoggerFactory.getLogger(AgentPermissionService.class);

    /** 缓存有效期：10 分钟 */
    private static final long TTL_MILLIS = 10L * 60 * 1000;

    private final ConcurrentHashMap<String, Cached> cache = new ConcurrentHashMap<>();

    /** 智能体管理员角色 code，可配置 */
    @Value("${agentmarket.admin-role-code:AIGC}")
    private String adminRoleCode;

    /** 角色所属应用 ID（平台普通角色统一按 1 处理） */
    @Value("${agentmarket.admin-app-id:1}")
    private String adminAppId;

    /** 应急白名单：逗号分隔的用户 ID */
    @Value("${agentmarket.admin-user-ids:}")
    private String adminUserIds;

    /** 部门管理员角色 code（空 = 未启用部门看板；启用后只能看本单位用量） */
    @Value("${agentmarket.dept-admin-role-code:}")
    private String deptAdminRoleCode;

    @Autowired(required = false)
    private SysRoleClient sysRoleClient;

    /**
     * 当前用户是否为智能体市场管理员。
     *
     * @param userId 用户 ID（可为 null）
     * @return true 表示有管理权限
     */
    public boolean isAdmin(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return false;
        }
        String uid = userId.trim();

        if (matchWhitelist(uid)) {
            return true;
        }

        Cached cached = cache.get(uid);
        if (cached != null && !cached.expired()) {
            return cached.admin;
        }

        boolean admin;
        try {
            admin = resolveByPlatform(uid);
        } catch (Exception e) {
            log.warn("[agent-market] 平台角色查询失败，回退端判定：userId={}", uid, e);
            // 平台不可用时不做硬性拒绝，退回旧行为，避免管理功能整体不可用
            return isAdminPlatform();
        }
        cache.put(uid, new Cached(admin));
        return admin;
    }

    /**
     * 当前用户是否有权操作指定智能体（管理员或发布人）。
     *
     * @param userId      用户 ID
     * @param publisherId 智能体发布人 ID
     * @return true 表示可操作
     */
    public boolean canOperate(String userId, String publisherId) {
        if (userId == null || userId.trim().isEmpty()) {
            return false;
        }
        if (userId.trim().equals(publisherId)) {
            return true;
        }
        return isAdmin(userId);
    }

    /**
     * 是否「部门管理员」（用量看板二期）：只能看本单位的用量。
     *
     * <p>角色 code 由 {@code agentmarket.dept-admin-role-code} 配置，默认空 = 未启用，
     * 此时行为与一期完全一致（仅平台管理员可看全量看板）。</p>
     *
     * @param userId 用户 ID
     * @return true 表示具备部门管理员角色
     */
    public boolean isDeptAdmin(String userId) {
        String code = deptAdminRoleCode == null ? "" : deptAdminRoleCode.trim();
        if (code.isEmpty() || userId == null || userId.trim().isEmpty()) {
            return false;
        }
        String uid = userId.trim();
        String cacheKey = "dept:" + uid;
        Cached cached = cache.get(cacheKey);
        if (cached != null && !cached.expired()) {
            return cached.admin;
        }
        boolean result = false;
        try {
            if (sysRoleClient != null) {
                List<SysRole> roles = sysRoleClient.getRolesByUserId(uid, adminAppId);
                if (roles != null) {
                    for (SysRole role : roles) {
                        if (role != null && code.equalsIgnoreCase(role.getRoleCode())) {
                            result = true;
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[agent-market] 部门管理员角色查询失败，按非部门管理员处理：userId={}", uid, e);
            return false;
        }
        cache.put(cacheKey, new Cached(result));
        return result;
    }

    /** 立即失效某个用户的权限缓存（角色调整后调用） */
    public void evict(String userId) {
        if (userId != null) {
            cache.remove(userId.trim());
            cache.remove("dept:" + userId.trim());
        }
    }

    @Autowired
    private RestClient restClient;

    /** 复用门户路由使用的授权菜单树，同一菜单的全部维护操作共用一个入口。 */
    public String requireCatalogMenu() {
        String userId = ThreadContextHelper.getUserId();
        if (userId == null || userId.trim().isEmpty()) {
            throw new BusinessException("请登录 CPS 后再维护智能体");
        }
        ResponseMsg<UserPermissionVO> response = restClient.doGet("system",
                "/api/appsys/user/UserRest/getUserPermissions/v1",
                new ParameterizedTypeReference<ResponseMsg<UserPermissionVO>>() {});
        UserPermissionVO permissions = RestClientUtils.getResponseBody(response);
        if (permissions == null || permissions.getUserInfo() == null
                || !userId.equals(permissions.getUserInfo().getId())) {
            throw new BusinessException("无法读取当前账号的 CPS 菜单，请重新登录后重试");
        }
        if (!hasCatalogMenu(permissions.getMenuList())) {
            throw new BusinessException("当前账号未分配“我的智能体”菜单");
        }
        return userId;
    }

    private boolean hasCatalogMenu(List<AppMenuDTO> menus) {
        if (menus != null) {
            for (AppMenuDTO menu : menus) {
                if ("/acmyagents".equals(menu.getPath()) || hasCatalogMenu(menu.getChildren())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean resolveByPlatform(String uid) {
        if (sysRoleClient == null) {
            throw new IllegalStateException("SysRoleClient 不可用（未注入）");
        }
        List<SysRole> roles = sysRoleClient.getRolesByUserId(uid, adminAppId);
        if (roles != null) {
            for (SysRole role : roles) {
                if (role != null && adminRoleCode.equalsIgnoreCase(role.getRoleCode())) {
                    return true;
                }
            }
        }
        return sysRoleClient.isAdministratorByUserId(uid);
    }

    private boolean matchWhitelist(String uid) {
        if (adminUserIds == null || adminUserIds.trim().isEmpty()) {
            return false;
        }
        String[] ids = adminUserIds.split(",");
        for (String id : ids) {
            if (uid.equals(id.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 回退用的「端判定」：读请求头 {@code X-Platform} 是不是 admin。
     *
     * <p>原实现引用成果共享模块的 {@code avicit.form.resultshare.common.RequestContext}，
     * 本工程没有该模块，按 {@code AgentMarketController} 已有的写法改成直接读 Servlet 请求头，
     * 语义保持一致（只作为平台角色查询异常时的兜底，正常路径仍按用户角色判定）。</p>
     */
    private boolean isAdminPlatform() {
        try {
            RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
            if (attrs instanceof ServletRequestAttributes) {
                HttpServletRequest request = ((ServletRequestAttributes) attrs).getRequest();
                return request != null && "admin".equalsIgnoreCase(request.getHeader("X-Platform"));
            }
        } catch (Exception ignored) {
            // 非 Web 线程（定时任务等）按非管理端处理
        }
        return false;
    }

    private static final class Cached {
        private final boolean admin;
        private final long expireAt;

        Cached(boolean admin) {
            this.admin = admin;
            this.expireAt = System.currentTimeMillis() + TTL_MILLIS;
        }

        boolean expired() {
            return System.currentTimeMillis() > expireAt;
        }
    }
}
