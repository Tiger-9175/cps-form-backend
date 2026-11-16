package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 系统设置 - 配置项更新请求 DTO
 *
 * <p>用于 SystemSettingsController 的 updateConfig 接口。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class SystemConfigUpdateRequest {

    /** 配置键 */
    @NotBlank
    private String configKey;

    /** 配置值 */
    @NotBlank
    private String configValue;

    public String getConfigKey() { return configKey; }
    public void setConfigKey(String configKey) { this.configKey = configKey; }

    public String getConfigValue() { return configValue; }
    public void setConfigValue(String configValue) { this.configValue = configValue; }

}
