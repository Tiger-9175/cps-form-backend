package avicit.form.resultshare.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 成果共享平台 {@link AuthFilter} 的注册配置。
 *
 * <p>合并进 cps-form 后，{@link AuthFilter} 与数据治理平台的同名过滤器默认 Bean 名
 * 冲突，故已显式命名为 {@code rsAuthFilter}；此处再用 {@link FilterRegistrationBean}
 * 限定 urlPatterns，配合 {@code shouldNotFilter} 仅作用于成果共享端点
 * （/api/form/result-*），见 01 §3.2.2 方案 A。</p>
 *
 * <p>认证开关由 {@code result-share.auth.enabled} 控制，合并后显式置为 false。</p>
 *
 * @author resultshare Team
 */
@Configuration
public class ResultShareAuthFilterConfig {

    /**
     * 注册成果共享平台认证过滤器。
     *
     * @param authFilter 已显式命名的认证过滤器 Bean（rsAuthFilter）
     * @return 过滤器注册对象
     */
    @Bean
    public FilterRegistrationBean<AuthFilter> rsAuthFilterRegistration(AuthFilter authFilter) {
        FilterRegistrationBean<AuthFilter> registration = new FilterRegistrationBean<>(authFilter);
        registration.setName("rsAuthFilter");
        registration.addUrlPatterns("/api/form/*");
        registration.setOrder(2);
        return registration;
    }
}
