package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.TokenUtil;
import avicit.form.datagovernance.dao.SysUserDao;
import avicit.form.datagovernance.entity.SysUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 认证服务实现。
 *
 * <p>将原本散落在 {@link avicit.form.datagovernance.rest.AuthController} 中的
 * 认证业务逻辑（用户查询、状态校验、Token 签发/验证）集中到此实现类中，
 * 使 Controller 回归纯编排角色。</p>
 *
 * <p>认证流程：</p>
 * <ol>
 *   <li>根据 userCode 查询 SYS_USER 表</li>
 *   <li>验证用户状态为 ACTIVE（非禁用/离职）</li>
 *   <li>使用 HMAC-SHA256 签发 JWT Token</li>
 * </ol>
 *
 * @author datagovernance Team
 * @since V5.5
 */
@Service
@DS("lcqd")
public class AuthServiceImpl implements IAuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    /** 用户数据访问 */
    @Autowired
    private SysUserDao sysUserDao;

    /** Token 签名密钥（生产环境必须配置强随机值） */
    @Value("${data-governance.auth.secret:DataGovDefaultSecretKey_ChangeMe!}")
    private String authSecret;

    /** Token 有效期（小时），默认 8 小时 */
    @Value("${data-governance.auth.expiry-hours:8}")
    private long expiryHours;

    @Override
    public Map<String, Object> login(String userCode, String password) {
        if (userCode == null || userCode.trim().isEmpty()) {
            throw new DataGovernanceException("用户名不能为空");
        }
        String code = userCode.trim();

        SysUser user = sysUserDao.findByCode(code);
        if (user == null) {
            log.warn("登录失败：用户不存在 — userCode={}", code);
            throw new DataGovernanceException("用户名或密码错误");
        }
        try {
            user.assertCanLogin();
        } catch (IllegalStateException e) {
            log.warn("登录失败：{} — userCode={}, status={}", e.getMessage(), code, user.getStatus());
            throw new DataGovernanceException("账户已被禁用，请联系管理员");
        }

        String token = TokenUtil.generateToken(user.getUserCode(), authSecret, expiryHours);
        long expiresIn = expiryHours * 3600;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("userCode", user.getUserCode());
        result.put("userName", user.getUserName());
        result.put("userId", user.getId());
        result.put("expiresIn", expiresIn);
        log.info("用户登录成功：userCode={}", code);
        return result;
    }

    @Override
    public Map<String, Object> refreshToken(String oldToken) {
        if (oldToken == null || oldToken.trim().isEmpty()) {
            throw new DataGovernanceException("Token 不能为空");
        }

        String userCode = TokenUtil.validateToken(oldToken.trim(), authSecret);
        if (userCode == null) {
            throw new DataGovernanceException("Token 无效或已过期，请重新登录");
        }

        SysUser user = sysUserDao.findByCode(userCode);
        if (user == null || !user.isActive()) {
            throw new DataGovernanceException("账户不存在或已禁用");
        }

        String newToken = TokenUtil.generateToken(user.getUserCode(), authSecret, expiryHours);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", newToken);
        result.put("expiresIn", expiryHours * 3600);
        return result;
    }

    @Override
    public void logout() {
        // 无状态设计：客户端删除 Token 即可
        // 预留 Token 黑名单扩展点
        log.debug("用户登出");
    }
}
