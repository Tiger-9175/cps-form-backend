package avicit.form.datagovernance.entity;

/**
 * 角色-模块权限关联实体 (SYS_ROLE_MODULE)
 *
 * <p>定义每个角色可访问的模块及权限级别。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysRoleModule {

    private Long id;
    private Long roleId;
    private Long moduleId;
    private String permType;        // ACCESS / READ / WRITE / ADMIN

    private java.util.Date createTime;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public Long getModuleId() { return moduleId; }
    public void setModuleId(Long moduleId) { this.moduleId = moduleId; }

    public String getPermType() { return permType; }
    public void setPermType(String permType) { this.permType = permType; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }
}
