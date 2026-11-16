package avicit.form.datagovernance.entity;

/**
 * 系统角色实体 (SYS_ROLE)
 *
 * <p>项目内部功能角色定义，分三类：PLATFORM（平台级）、DATA（数据级）、MODULE（模块级）。
 * 与公司权限系统通过 MAPPING_EXT_ROLE_ID 映射。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysRole {

    private Long id;
    private String roleCode;
    private String roleName;
    private String roleType;        // PLATFORM / DATA / MODULE
    private Integer roleLevel;
    private String description;
    private String status;          // ACTIVE / DISABLED

    /** 公司权限系统的角色ID */
    private String mappingExtRoleId;
    /** 公司权限系统的角色名称 */
    private String mappingExtRoleName;
    private java.util.Date mappingLastSync;

    private java.util.Date createTime;
    private java.util.Date updateTime;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }

    public String getRoleType() { return roleType; }
    public void setRoleType(String roleType) { this.roleType = roleType; }

    public Integer getRoleLevel() { return roleLevel; }
    public void setRoleLevel(Integer roleLevel) { this.roleLevel = roleLevel; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMappingExtRoleId() { return mappingExtRoleId; }
    public void setMappingExtRoleId(String mappingExtRoleId) { this.mappingExtRoleId = mappingExtRoleId; }

    public String getMappingExtRoleName() { return mappingExtRoleName; }
    public void setMappingExtRoleName(String mappingExtRoleName) { this.mappingExtRoleName = mappingExtRoleName; }

    public java.util.Date getMappingLastSync() { return mappingLastSync; }
    public void setMappingLastSync(java.util.Date mappingLastSync) { this.mappingLastSync = mappingLastSync; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }

    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date updateTime) { this.updateTime = updateTime; }
}
