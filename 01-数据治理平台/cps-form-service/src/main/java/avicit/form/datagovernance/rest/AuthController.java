package avicit.form.datagovernance.rest;

import avicit.form.datagovernance.common.ApiResponse;
import avicit.form.datagovernance.service.IAuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 认证 Controller — 登录/登出/Token 刷新。
 *
 * <p>提供基于 userCode 的 Token 认证端点。
 * 认证业务逻辑已提取至 {@link IAuthService}，Controller 仅做请求参数提取和响应包装。</p>
 *
 * <p>V5.5 重构：移除对 SysUserDao 的直接依赖（越层访问），
 * 改为注入 IAuthService 接口（符合 DIP）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
@RestController
@RequestMapping("/api/form/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private IAuthService authService;

    /**
     * 用户登录 — 签发认证 Token。
     *
     * <p>请求体：{@code {"userCode": "zhangsan", "password": "xxx"}}（密码字段保留用于 SSO 对接）</p>
     * <p>响应：{@code {"token": "xxx", "userCode": "zhangsan", "userName": "张三", "expiresIn": 28800}}</p>
     */
    @PostMapping("/login")
    public ApiResponse<?> login(@RequestBody Map<String, String> loginData) {
        String userCode = loginData.get("userCode");
        String password = loginData.get("password");

        Map<String, Object> result = authService.login(userCode, password);
        log.info("用户登录成功：userCode={}", userCode);
        return ApiResponse.success(result);
    }

    /**
     * 刷新 Token（使用旧 Token 换取新 Token）。
     */
    @PostMapping("/refresh")
    public ApiResponse<?> refresh(@RequestBody Map<String, String> data) {
        String oldToken = data.get("token");
        Map<String, Object> result = authService.refreshToken(oldToken);
        return ApiResponse.success(result);
    }

    /**
     * 登出（客户端删除 Token 即可，服务端无需操作）。
     */
    @PostMapping("/logout")
    public ApiResponse<?> logout() {
        authService.logout();
        return ApiResponse.success("已登出");
    }
}


