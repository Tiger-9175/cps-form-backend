package avicit.form.datagovernance.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 数据治理平台 {@link AuthFilter} 的注册配置。
 *
 * <p>合并进 cps-form 后，数据治理与成果共享两个平台存在同名 {@code AuthFilter}，
 * 其默认 Bean 名（{@code authFilter}）相同，会触发 Boot 2.7 的
 * {@code BeanDefinitionOverrideException}；故 {@link AuthFilter} 已显式命名为
 * {@code dgAuthFilter}，并在此用 {@link FilterRegistrationBean} 限定 urlPatterns，
 * 避免影响宿主与成果共享端点（01 §3.2.2 方案 A）。</p>
 *
 * <p>认证开关由 {@code data-governance.auth.enabled} 控制，合并后显式置为 false。</p>
 *
 * @author datagovernance Team
 */
@Configuration
public class DataGovernanceAuthFilterConfig {

    /**
     * 注册数据治理平台认证过滤器，仅作用于数据治理端点前缀。
     *
     * @param authFilter 已显式命名的认证过滤器 Bean（dgAuthFilter）
     * @return 过滤器注册对象
     */
    @Bean
    public FilterRegistrationBean<AuthFilter> dgAuthFilterRegistration(AuthFilter authFilter) {
        FilterRegistrationBean<AuthFilter> registration = new FilterRegistrationBean<>(authFilter);
        registration.setName("dgAuthFilter");
        registration.addUrlPatterns("/api/form/*", "/api/dispatch", "/api/dispatch/*");
        registration.setOrder(1);
        return registration;
    }
}
