package avicit.form.datagovernance.entity;

/**
 * 用户-组织关联实体 (SYS_USER_ORG)
 *
 * <p>一个用户可属于多个组织（主岗+兼岗）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysUserOrg {

    private Long id;
    private Long userId;
    private Long orgId;
    private String isPrimary;       // 0=兼岗, 1=主岗
    private String positionName;
    private Integer sortOrder;

    /** 公司HR系统的人员-组织关系ID */
    private String mappingHrRelId;
    private java.util.Date mappingLastSync;

    private java.util.Date createTime;
    private java.util.Date updateTime;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getOrgId() { return orgId; }
    public void setOrgId(Long orgId) { this.orgId = orgId; }

    public String getIsPrimary() { return isPrimary; }
    public void setIsPrimary(String isPrimary) { this.isPrimary = isPrimary; }

    public String getPositionName() { return positionName; }
    public void setPositionName(String positionName) { this.positionName = positionName; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getMappingHrRelId() { return mappingHrRelId; }
    public void setMappingHrRelId(String mappingHrRelId) { this.mappingHrRelId = mappingHrRelId; }

    public java.util.Date getMappingLastSync() { return mappingLastSync; }
    public void setMappingLastSync(java.util.Date mappingLastSync) { this.mappingLastSync = mappingLastSync; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }

    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date updateTime) { this.updateTime = updateTime; }
}
