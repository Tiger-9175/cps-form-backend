package avicit.form.datagovernance.dto;

import java.util.List;

/**
 * 系统设置 - 入口配置更新请求 DTO
 *
 * <p>用于 SystemSettingsController 的 updateEntries 接口。</p>
 *
 * <p>结构说明：</p>
 * <ul>
 *   <li>admin: 管理员可见入口列表（可选）</li>
 *   <li>business: 业务用户可见入口列表（可选）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class SystemEntriesUpdateRequest {

    /** 管理员入口列表 */
    private List<String> admin;

    /** 业务用户入口列表 */
    private List<String> business;

    public List<String> getAdmin() { return admin; }
    public void setAdmin(List<String> admin) { this.admin = admin; }

    public List<String> getBusiness() { return business; }
    public void setBusiness(List<String> business) { this.business = business; }

}
