package avicit.form.datagovernance.service;

import avicit.form.datagovernance.entity.SysUser;

import java.util.Map;

/**
 * 认证服务接口。
 *
 * <p>职责：用户身份验证、Token 签发/刷新、登出。
 * 从 {@link avicit.form.datagovernance.rest.AuthController} 中提取，
 * 解决 Controller 直接依赖 DAO 的越层访问问题（DIP 违规）。</p>
 *
 * <p>未来接入企业 SSO 时，只需替换本接口的实现类即可，
 * Controller 和 Token 签发逻辑无需修改。</p>
 *
 * @author datagovernance Team
 * @since V5.5
 */
public interface IAuthService {

    /**
     * 用户登录 — 验证身份并签发 Token。
     *
     * @param userCode 用户代码（来自前端登录表单）
     * @param password 密码（预留字段，当前未接入密码体系）
     * @return 包含 token、userCode、userName、userId、expiresIn 的结果 Map
     */
    Map<String, Object> login(String userCode, String password);

    /**
     * 刷新 Token — 用有效旧 Token 换取新 Token。
     *
     * @param oldToken 当前有效 Token
     * @return 包含 token、expiresIn 的结果 Map
     */
    Map<String, Object> refreshToken(String oldToken);

    /**
     * 用户登出。
     * 当前为无状态设计（客户端删除 Token 即可），保留用于后续 Token 黑名单等扩展。
     */
    void logout();
}
