package avicit.form.datagovernance.entity;

/**
 * 组织机构实体 (SYS_ORG)
 *
 * <p>部门→办所→科室→组 四级树形结构。
 * 内网部署后由 DBA JOB 从公司组织架构表同步，MAPPING_HR_ORG_ID 为映射桥梁。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysOrg {

    private Long id;
    private String orgCode;
    private String orgName;
    private String orgType;         // DEPT / OFFICE / SECTION / GROUP
    private Long parentId;
    private String orgPath;         // /财务部/核算办/应收科/
    private Integer sortOrder;
    private String status;          // ACTIVE / DISABLED
    private Long leaderUserId;

    /** 公司HR系统的组织ID */
    private String mappingHrOrgId;
    /** 公司HR系统的上级组织ID */
    private String mappingHrParentId;
    /** 最近一次同步时间 */
    private java.util.Date mappingLastSync;

    private java.util.Date createTime;
    private java.util.Date updateTime;
    private String remark;

    /** 子节点列表（Java 层构建树，非数据库字段） */
    private java.util.List<SysOrg> children;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }

    public String getOrgType() { return orgType; }
    public void setOrgType(String orgType) { this.orgType = orgType; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getOrgPath() { return orgPath; }
    public void setOrgPath(String orgPath) { this.orgPath = orgPath; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getLeaderUserId() { return leaderUserId; }
    public void setLeaderUserId(Long leaderUserId) { this.leaderUserId = leaderUserId; }

    public String getMappingHrOrgId() { return mappingHrOrgId; }
    public void setMappingHrOrgId(String mappingHrOrgId) { this.mappingHrOrgId = mappingHrOrgId; }

    public String getMappingHrParentId() { return mappingHrParentId; }
    public void setMappingHrParentId(String mappingHrParentId) { this.mappingHrParentId = mappingHrParentId; }

    public java.util.Date getMappingLastSync() { return mappingLastSync; }
    public void setMappingLastSync(java.util.Date mappingLastSync) { this.mappingLastSync = mappingLastSync; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }

    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date updateTime) { this.updateTime = updateTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public java.util.List<SysOrg> getChildren() { return children; }
    public void setChildren(java.util.List<SysOrg> children) { this.children = children; }
}
