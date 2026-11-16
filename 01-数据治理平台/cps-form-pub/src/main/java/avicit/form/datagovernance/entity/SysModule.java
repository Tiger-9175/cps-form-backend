package avicit.form.datagovernance.entity;

/**
 * 模块定义实体 (SYS_MODULE)
 *
 * <p>定义项目内各功能模块/菜单/API，用于模块级访问控制。
 * 支持 MENU / BUTTON / API 三种类型，树形结构。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-23
 */
public class SysModule {

    private Long id;
    private String moduleCode;
    private String moduleName;
    private String moduleType;      // MENU / BUTTON / API
    private Long parentId;
    private String routePath;       // 前端路由路径
    private String apiPath;         // 后端API路径（模块级拦截）
    private String platform;        // ADMIN / BUSINESS / COMMON
    private String icon;
    private Integer sortOrder;
    private String status;          // ACTIVE / DISABLED
    private String remark;

    private java.util.Date createTime;
    private java.util.Date updateTime;

    /** 子模块列表（Java 层构建树） */
    private java.util.List<SysModule> children;

    // ============ Getter/Setter ============

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getModuleCode() { return moduleCode; }
    public void setModuleCode(String moduleCode) { this.moduleCode = moduleCode; }

    public String getModuleName() { return moduleName; }
    public void setModuleName(String moduleName) { this.moduleName = moduleName; }

    public String getModuleType() { return moduleType; }
    public void setModuleType(String moduleType) { this.moduleType = moduleType; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getRoutePath() { return routePath; }
    public void setRoutePath(String routePath) { this.routePath = routePath; }

    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public java.util.Date getCreateTime() { return createTime; }
    public void setCreateTime(java.util.Date createTime) { this.createTime = createTime; }

    public java.util.Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(java.util.Date updateTime) { this.updateTime = updateTime; }

    public java.util.List<SysModule> getChildren() { return children; }
    public void setChildren(java.util.List<SysModule> children) { this.children = children; }
}
