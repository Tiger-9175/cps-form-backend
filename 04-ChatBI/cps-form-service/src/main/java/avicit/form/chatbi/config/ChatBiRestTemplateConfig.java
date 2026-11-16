package avicit.form.chatbi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * 指标平台外呼专用 RestTemplate：独立超时，避免拖住全局 HTTP 客户端。
 * 明确不跟随重定向（SimpleClientHttpRequestFactory 默认不跟随）。
 */
@Configuration
public class ChatBiRestTemplateConfig {

    @Bean("chatBiRestTemplate")
    public RestTemplate chatBiRestTemplate(ChatBiProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.getMetric().getConnectTimeoutMs());
        factory.setReadTimeout(props.getMetric().getReadTimeoutMs());
        return new RestTemplate(factory);
    }
}
