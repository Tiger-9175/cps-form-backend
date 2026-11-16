package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 表关系配置 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * <p><b>可编辑字段</b>：Service 层 {@code updateRelation} 实际仅更新
 * {@code relationType} 与 {@code description} 两个字段，其余字段用于前端表单回显。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableRelationConfigUpdateRequest {

    /** 主键 ID */
    @NotNull
    private Long id;

    /** 子表名 */
    @NotBlank
    private String childTable;

    /** 子表字段 */
    @NotBlank
    private String childColumn;

    /** 子表空间 */
    private String childTablespace;

    /** 父表名 */
    @NotBlank
    private String parentTable;

    /** 父表字段 */
    @NotBlank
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

    /** 关系类型 — Service 层实际可编辑字段 */
    private String relationType;

    /** 关系描述 — Service 层实际可编辑字段 */
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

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

    public String getRelationType() { return relationType; }
    public void setRelationType(String relationType) { this.relationType = relationType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

}