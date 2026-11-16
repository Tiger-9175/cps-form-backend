package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 标准目录 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataStandardCatalogUpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 目录编码（数据库 NOT NULL + 唯一约束） */
    @NotBlank
    private String catalogCode;

    /** 目录名 */
    @NotNull
    private String catalogName;

    /** 父节点ID */
    private Long parentId;

    /** 目录描述 */
    private String description;

    /** 排序 */
    private Integer sortOrder;

    /** 状态：ACTIVE/INACTIVE/ARCHIVED */
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCatalogCode() { return catalogCode; }
    public void setCatalogCode(String catalogCode) { this.catalogCode = catalogCode; }

    public String getCatalogName() { return catalogName; }
    public void setCatalogName(String catalogName) { this.catalogName = catalogName; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

}