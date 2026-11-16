package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * API Key 申请请求 DTO
 *
 * <p>用于 POST /api/form/api-key/apply 端点的请求体。</p>
 *
 * <p>当前 Service 层 createApiKey 方法仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ApiKeyApplyRequest {

    /** 应用名称，必填 */
    @NotBlank
    private String appName;
    /** 授权范围，必填 */
    @NotBlank
    private String scope;
    /** 有效期天数，可选 */
    private Integer expireDays;
    /** 描述说明，可选 */
    private String description;
    /** 速率限制（次/分钟），可选 */
    private Integer rateLimit;

    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    public Integer getExpireDays() { return expireDays; }
    public void setExpireDays(Integer expireDays) { this.expireDays = expireDays; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getRateLimit() { return rateLimit; }
    public void setRateLimit(Integer rateLimit) { this.rateLimit = rateLimit; }
}
