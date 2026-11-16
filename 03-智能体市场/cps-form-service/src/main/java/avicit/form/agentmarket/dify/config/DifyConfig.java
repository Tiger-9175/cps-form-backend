package avicit.form.agentmarket.dify.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Dify 集成配置
 *
 * <p>提供 Dify 服务的全局默认地址与默认 API Key，支持通过 application 配置覆盖：
 * <ul>
 *   <li>{@code dify.base-url}：Dify 服务基础地址（含 /v1 前缀）。
 *       本地 docker 部署通常为 {@code http://localhost/v1}</li>
 *   <li>{@code dify.api-key}：平台默认智能体的 API Key（app-xxx）</li>
 * </ul>
 *
 * <p>智能体市场中的每个智能体可通过 {@code DIFY_BASE_URL} / {@code DIFY_APP_KEY}
 * 字段覆盖此全局默认值，实现「一个智能体绑定一个 Dify 应用」。</p>
 *
 * @author agentmarket Team
 */
// ★ bean 名显式指定：内网环境会把本项目与其他含 avicit.Dify.chat.config.DifyConfig 的项目一起扫描，
// 默认 bean 名按类简名生成（difyConfig）会撞名并抛 ConflictingBeanDefinitionException，故统一加 agentMarket 前缀。
@Configuration("agentMarketDifyConfig")
public class DifyConfig {

    /**
     * 全局默认 Dify 服务地址（含 /v1 前缀），必须通过 {@code dify.base-url} 配置。
     *
     * <p>不再内置任何明文内网地址：地址属于环境信息，硬编码会导致换环境后调错服务。</p>
     */
    public static String BASE_URL = "";

    /**
     * 全局默认 API Key，必须通过 {@code dify.api-key} 配置。
     *
     * <p>不再内置明文密钥：避免真实 key 随源码/jar 扩散。智能体市场里每个智能体
     * 通常绑定自己的 {@code DIFY_APP_KEY}，本项仅作兜底。</p>
     */
    public static String API_KEY = "";

    /**
     * 从配置注入全局默认地址；未配置时保留既有内网默认地址，
     * 本地 docker 部署时可在 application 配置为 {@code http://localhost/v1}。
     */
    @Value("${dify.base-url:}")
    public void setBaseUrl(String baseUrl) {
        if (baseUrl != null && !baseUrl.trim().isEmpty()) {
            BASE_URL = baseUrl.trim();
        }
    }

    /**
     * 从配置注入全局默认 API Key；未配置时保留既有默认值。
     */
    @Value("${dify.api-key:}")
    public void setApiKey(String apiKey) {
        if (apiKey != null && !apiKey.trim().isEmpty()) {
            API_KEY = apiKey.trim();
        }
    }
}
