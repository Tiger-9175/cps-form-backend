package avicit.form.datagovernance.entity;

/**
 * 用户-角色关联实体 (SYS_USER_ROLE)
 *
 * <p>支持按组织(GRANT_ORG_ID)或表(GRANT_TABLE_ID)限定角色生效范围。
 * NULL 表示全局生效。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysUserRole {

    private Long id;
    private Long userId;
    private Long roleId;
    private Long grantOrgId;        // 角色生效组织范围，NULL=全局
    private Long grantTableId;      // 角色生效表范围，NULL=不限定

    /** 公司权限系统的人员-角色分配ID */
    private String mappingExtAssignId;
    private java.util.Date mappingLastSync;

    private java.util.Date createTime;
    private java.util.Date updateTime;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public Long getGrantOrgId() { return grantOrgId; }
    public void setGrantOrgId(Long grantOrgId) { this.grantOrgId = grantOrgId; }

    public Long getGrantTableId() { return grantTableId; }
    public void setGrantTableId(Long grantTableId) { this.grantTableId = grantTableId; }

    public String getMappingExtAssignId() { return mappingExtAssignId; }
    public void setMappingExtAssignId(String mappingExtAssignId) { this.mappingExtAssignId = mappingExtAssignId; }

    public java.util.Date getMappingLastSync() { return mappingLastSync; }
    public void setMappingLastSync(java.util.Date mappingLastSync) { this.mappingLastSync = mappingLastSync; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }

    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date updateTime) { this.updateTime = updateTime; }
}
