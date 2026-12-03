package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 主数据域 (MDM_DOMAIN)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmDomain {

    private Long id;
    private String domainCode;
    private String domainName;
    private String description;
    private String icon;
    private Integer sortOrder;
    private String ownerUser;
    private String status;
    private String createTime;
    private String updateTime;

    // P0 标签字段：业务域关联 + 安全分级关联
    private String businessDomainCode;
    private String businessDomainName;
    private String securityGradeCode;
    private String securityGradeName;

    // P1 标签字段：元数据表关联 + 数据标准引用
    private Long metaTableId;
    private Long standardItemId;

    // P2 标签字段：资产分类目录关联（GB/T 47949）
    private Long assetCatalogId;
    private String assetCatalogName;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDomainCode() { return domainCode; }
    public void setDomainCode(String domainCode) { this.domainCode = domainCode; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getOwnerUser() { return ownerUser; }
    public void setOwnerUser(String ownerUser) { this.ownerUser = ownerUser; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getBusinessDomainCode() { return businessDomainCode; }
    public void setBusinessDomainCode(String businessDomainCode) { this.businessDomainCode = businessDomainCode; }

    public String getBusinessDomainName() { return businessDomainName; }
    public void setBusinessDomainName(String businessDomainName) { this.businessDomainName = businessDomainName; }

    public String getSecurityGradeCode() { return securityGradeCode; }
    public void setSecurityGradeCode(String securityGradeCode) { this.securityGradeCode = securityGradeCode; }

    public String getSecurityGradeName() { return securityGradeName; }
    public void setSecurityGradeName(String securityGradeName) { this.securityGradeName = securityGradeName; }

    public Long getMetaTableId() { return metaTableId; }
    public void setMetaTableId(Long metaTableId) { this.metaTableId = metaTableId; }

    public Long getStandardItemId() { return standardItemId; }
    public void setStandardItemId(Long standardItemId) { this.standardItemId = standardItemId; }

    public Long getAssetCatalogId() { return assetCatalogId; }
    public void setAssetCatalogId(Long assetCatalogId) { this.assetCatalogId = assetCatalogId; }

    public String getAssetCatalogName() { return assetCatalogName; }
    public void setAssetCatalogName(String assetCatalogName) { this.assetCatalogName = assetCatalogName; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "MdmDomain{" +
                "id=" + id +
                ", domainCode='" + domainCode + '\'' +
                ", domainName='" + domainName + '\'' +
                ", description='" + description + '\'' +
                ", businessDomainCode='" + businessDomainCode + '\'' +
                ", ownerUser='" + ownerUser + '\'' +
                ", status='" + status + '\'' +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                '}';
    }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
}
