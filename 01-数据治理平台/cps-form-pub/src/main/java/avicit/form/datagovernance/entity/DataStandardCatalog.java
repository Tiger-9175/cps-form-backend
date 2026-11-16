package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.util.List;

/**
 * 数据标准目录实体 (DATA_STANDARD_CATALOG)
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
public class DataStandardCatalog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String catalogCode;
    private String catalogName;
    private Long domainId;
    private Long parentId;
    private String description;
    private Integer sortOrder;
    private String status;
    /** 子目录列表（仅用于目录树组装，非持久化字段） */
    private List<DataStandardCatalog> children;

    public String getCatalogCode() { return catalogCode; }
    public void setCatalogCode(String catalogCode) { this.catalogCode = catalogCode; }

    public String getCatalogName() { return catalogName; }
    public void setCatalogName(String catalogName) { this.catalogName = catalogName; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<DataStandardCatalog> getChildren() { return children; }
    public void setChildren(List<DataStandardCatalog> children) { this.children = children; }

    @Override
    public String toString() {
        return "DataStandardCatalog{" +
                "id=" + getId() +
                ", catalogCode='" + catalogCode + '\'' +
                ", catalogName='" + catalogName + '\'' +
                ", domainId=" + domainId +
                ", parentId=" + parentId +
                ", description='" + description + '\'' +
                ", sortOrder=" + sortOrder +
                ", status='" + status + '\'' +
                ", createTime='" + getCreateTime() + '\'' +
                ", updateTime='" + getUpdateTime() + '\'' +
                '}';
    }
}
