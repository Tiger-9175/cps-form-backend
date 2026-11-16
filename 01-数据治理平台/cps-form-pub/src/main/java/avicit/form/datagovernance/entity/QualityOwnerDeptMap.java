package avicit.form.datagovernance.entity;

/**
 * 库(owner) → 责任部门/责任人 映射实体 (QUALITY_OWNER_DEPT_MAP)
 *
 * <p>L2 工单派单的<b>兜底解析层</b>。派单责任人按以下优先级解析：</p>
 * <ol>
 *   <li>{@code TABLE_BUSINESS_META.OWNER_DEPT / OWNER_USER}（按表名，最精确）</li>
 *   <li>{@code ASSET_OWNERSHIP}（按业务对象）</li>
 *   <li><b>本表</b>（按库 owner，兜底）</li>
 *   <li>都解析不到 → 标记为 {@code UNASSIGNED}，由人工指派</li>
 * </ol>
 *
 * <p><b>为什么必须有本表</b>：实测 {@code TABLE_BUSINESS_META} 仅覆盖 4 张问题表
 * 且只 1 张有 OWNER_DEPT，{@code ASSET_OWNERSHIP} 为空——若没有 owner 级兜底，
 * L2 派单将无对象可派。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
public class QualityOwnerDeptMap {

    /** 主键 */
    private Long id;
    /** 库（schema/owner）名称 */
    private String ownerName;
    /** 责任部门 */
    private String deptName;
    /** 责任人 */
    private String assignee;
    /** 联系方式 */
    private String contact;
    /** 是否启用：1启用 / 0停用 */
    private Integer enabled;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
