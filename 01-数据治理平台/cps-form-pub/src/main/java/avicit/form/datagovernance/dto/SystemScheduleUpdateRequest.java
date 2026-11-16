package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 系统设置 - 调度启停请求 DTO
 *
 * <p>用于 SystemSettingsController 的 updateSchedule 接口。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class SystemScheduleUpdateRequest {

    /** 是否启用调度 */
    @NotNull
    private Boolean enabled;

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

}
