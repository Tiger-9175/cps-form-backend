package avicit.form.chatbi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** 注册 ChatBI 管理接口认证拦截器。 */
@Configuration
public class ChatBiWebConfig implements WebMvcConfigurer {

    private final ChatBiAdminInterceptor adminInterceptor;

    public ChatBiWebConfig(ChatBiAdminInterceptor adminInterceptor) {
        this.adminInterceptor = adminInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/form/chatbi-metric/**")
                .addPathPatterns("/api/form/chatbi-setting/**")
                .addPathPatterns("/api/form/chatbi-conversation/feedback/golden-cases/**");
    }
}
