package avicit.form.agentmarket.supermarket.service;

import avicit.platform6.api.system.SysUserClient;
import avicit.platform6.api.sysuser.dto.SysUser;
import avicit.platform6.core.context.ThreadContextHelper;
import avicit.platform6.core.exception.BusinessException;
import avicit.platform6.core.spring.SpringFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 免密登录的身份来源：在 CPS 后端本地把当前登录人查一次，供签票使用。
 *
 * <p>为什么放在这里：CPS 后端本来就知道当前登录人，也不缺用户库连接。
 * 签票前查一次，把规范登录名、姓名、邮箱一起签进票据，IdP 就只需要验签，
 * 免密链路不再依赖 IdP（cps-oidc）的 /admin 数据库配置。
 *
 * <p>用户库访问走平台标准的 {@link SysUserClient}（与 cps-form 现有
 * {@code SysLogUtil} 用法一致），不在业务代码里直连 SYS_USER 表。
 *
 * <p>三档取值，逐级降级，保证「能免密」优先于「信息更全」：
 * <ol>
 *   <li>平台用户服务可用 → 校验账号状态，取姓名 / 邮箱 / 编号；</li>
 *   <li>平台用户服务异常（超时、未装配）→ 用登录上下文里的姓名，邮箱按 {@code 登录名@cps.local} 兜底；</li>
 *   <li>连上下文姓名都没有 → 姓名用登录名。</li>
 * </ol>
 * 邮箱兜底口径与 cps-oidc 的 {@code load_cps_user} 完全一致，老用户不会因此被关联成新账号。
 *
 * @author cps5-dev
 */
@Service
public class AgentUserProfileService {

    private static final Logger logger = LoggerFactory.getLogger(AgentUserProfileService.class);

    /** 启用状态值，与 SYS_USER.STATUS 一致。 */
    private static final String STATUS_ENABLED = "1";

    /** 身份信息（签进票据的字段）。 */
    public static class Identity {
        private final String loginName;
        private final String name;
        private final String email;
        private final String no;

        Identity(String loginName, String name, String email, String no) {
            this.loginName = loginName;
            this.name = name;
            this.email = email;
            this.no = no;
        }

        public String getLoginName() {
            return loginName;
        }

        public String getName() {
            return name;
        }

        public String getEmail() {
            return email;
        }

        public String getNo() {
            return no;
        }
    }

    /**
     * 取当前登录人的规范身份，账号不存在或已停用时直接抛业务异常（不签票）。
     *
     * @param loginName 当前会话里的登录名
     */
    public Identity require(String loginName) {
        String login = loginName == null ? "" : loginName.trim();
        if (login.isEmpty()) {
            throw new BusinessException("登录状态已失效，请重新登录后再试");
        }

        SysUserClient client = sysUserClient();
        if (client != null) {
            try {
                SysUser user = client.getSysUserByLoginName(login);
                if (user == null) {
                    // 平台侧按生效状态过滤，取不到即视为不存在或已停用
                    throw new BusinessException("账号不存在或已停用，请联系管理员");
                }
                String status = user.getStatus();
                if (status != null && !status.trim().isEmpty() && !STATUS_ENABLED.equals(status.trim())) {
                    throw new BusinessException("账号已被停用，请联系管理员");
                }
                Identity identity = new Identity(login,
                        nameOrDefault(user.getName(), login),
                        emailOrDefault(user.getEmail(), login),
                        user.getNo() == null ? "" : user.getNo().trim());
                logger.debug("免密身份取自平台用户服务: login={}, name={}", login, identity.getName());
                return identity;
            } catch (BusinessException e) {
                throw e;
            } catch (Exception e) {
                // 平台用户服务不可用时不阻断免密：用上下文姓名 + 规范邮箱兜底
                logger.warn("读取平台用户信息失败，改用登录上下文: login={}, err={}", login, e.toString());
            }
        }

        String contextName = null;
        try {
            contextName = ThreadContextHelper.getUserName();
        } catch (Exception ignored) {
            // 上下文未填充时忽略，仍用登录名兜底
        }
        Identity identity = new Identity(login, nameOrDefault(contextName, login),
                emailOrDefault(null, login), "");
        logger.info("免密身份取自登录上下文: login={}, name={}", login, identity.getName());
        return identity;
    }

    private SysUserClient sysUserClient() {
        try {
            return SpringFactory.getBean(SysUserClient.class);
        } catch (Exception e) {
            logger.warn("平台用户服务未装配，免密身份将使用登录上下文: {}", e.toString());
            return null;
        }
    }

    private static String nameOrDefault(String name, String login) {
        return (name == null || name.trim().isEmpty()) ? login : name.trim();
    }

    /** 与 cps-oidc 的邮箱口径保持一致：空邮箱用 {@code 登录名@cps.local}。 */
    private static String emailOrDefault(String email, String login) {
        return (email == null || email.trim().isEmpty()) ? login + "@cps.local" : email.trim();
    }
}
