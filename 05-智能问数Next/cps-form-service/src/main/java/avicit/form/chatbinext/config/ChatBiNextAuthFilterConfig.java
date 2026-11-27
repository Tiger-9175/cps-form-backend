package avicit.form.chatbinext.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 智能问数 Next 鉴权 Filter 注册配置。
 *
 * <p>与数据治理、成果共享同构：Filter 本体是 {@code @Component}，此处用
 * {@link FilterRegistrationBean} 显式命名并限定 {@code urlPatterns}，
 * 避免影响宿主与其它子平台端点。认证开关由 {@code chatbi-next.auth.*} 控制。</p>
 */
@Configuration
public class ChatBiNextAuthFilterConfig {

    @Bean
    public FilterRegistrationBean<ChatBiNextAuthFilter> chatBiNextAuthFilterRegistration(
            ChatBiNextAuthFilter authFilter) {
        FilterRegistrationBean<ChatBiNextAuthFilter> registration =
                new FilterRegistrationBean<>(authFilter);
        registration.setName("chatBiNextAuthFilter");
        registration.addUrlPatterns("/api/chatbi-next/*");
        registration.setOrder(3);
        return registration;
    }
}
