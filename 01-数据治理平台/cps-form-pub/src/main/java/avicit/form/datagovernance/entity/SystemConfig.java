package avicit.form.datagovernance.entity;

import java.time.LocalDateTime;

/**
 * 系统配置实体
 * 存储系统级配置项，包括权重参数、全局开关等
 *
 * @author datagovernance Team
 * @since V3.9.0
 */
public class SystemConfig {

    /** 主键，自增 */
    private Long id;
    /** 配置键 */
    private String configKey;
    /** 配置值 */
    private String configValue;
    /** 配置描述 */
    private String description;
    /** 所属分组：SCHEDULE / WEIGHT / GLOBAL / ENTRY */
    private String configGroup;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 更新人 */
    private String updateUser;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getConfigKey() { return configKey; }
    public void setConfigKey(String configKey) { this.configKey = configKey; }

    public String getConfigValue() { return configValue; }
    public void setConfigValue(String configValue) { this.configValue = configValue; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getConfigGroup() { return configGroup; }
    public void setConfigGroup(String configGroup) { this.configGroup = configGroup; }

    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }

    public String getUpdateUser() { return updateUser; }
    public void setUpdateUser(String updateUser) { this.updateUser = updateUser; }
}
