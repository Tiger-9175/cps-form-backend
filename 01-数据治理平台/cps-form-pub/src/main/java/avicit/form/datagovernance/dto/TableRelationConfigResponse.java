package avicit.form.datagovernance.dto;

/**
 * 表关系配置 - 响应 DTO
 *
 * <p>包含所有字段（含 id/createTime/updateTime/createBy/updateBy）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableRelationConfigResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 子表名 */
    private String childTable;

    /** 子表字段 */
    private String childColumn;

    /** 子表空间 */
    private String childTablespace;

    /** 父表名 */
    private String parentTable;

    /** 父表字段 */
    private String parentColumn;

    /** 父表空间 */
    private String parentTablespace;

    /** 状态:APPROVED/PENDING/REJECTED/DELETED */
    private String status;

    /** 置信度 */
    private Double confidence;

    /** 发现时间 */
    private String discoverTime;

    /** 创建者 */
    private String creator;

    /** 是否跨表空间:0/1 */
    private Integer isCross;

    /** 备注 */
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getChildTable() { return childTable; }
    public void setChildTable(String childTable) { this.childTable = childTable; }

    public String getChildColumn() { return childColumn; }
    public void setChildColumn(String childColumn) { this.childColumn = childColumn; }

    public String getChildTablespace() { return childTablespace; }
    public void setChildTablespace(String childTablespace) { this.childTablespace = childTablespace; }

    public String getParentTable() { return parentTable; }
    public void setParentTable(String parentTable) { this.parentTable = parentTable; }

    public String getParentColumn() { return parentColumn; }
    public void setParentColumn(String parentColumn) { this.parentColumn = parentColumn; }

    public String getParentTablespace() { return parentTablespace; }
    public void setParentTablespace(String parentTablespace) { this.parentTablespace = parentTablespace; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getDiscoverTime() { return discoverTime; }
    public void setDiscoverTime(String discoverTime) { this.discoverTime = discoverTime; }

    public String getCreator() { return creator; }
    public void setCreator(String creator) { this.creator = creator; }

    public Integer getIsCross() { return isCross; }
    public void setIsCross(Integer isCross) { this.isCross = isCross; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

}