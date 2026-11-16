package avicit.form.datagovernance.dto;

import avicit.form.datagovernance.entity.AssetTag;
import avicit.form.datagovernance.entity.BusinessObjectApi;
import avicit.form.datagovernance.entity.BusinessObjectTable;

import java.math.BigDecimal;
import java.util.List;

/**
 * 业务对象 - 响应 DTO
 *
 * <p>包含业务对象全部字段（含 id/createTime/updateTime/createBy/updateBy 审计字段），
 * 并聚合关联的标签列表、映射表列表、映射API列表，用于详情页展示。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObjectResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间（yyyy-MM-dd HH:mm:ss） */
    private String createTime;
    /** 更新时间（yyyy-MM-dd HH:mm:ss） */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 业务对象名称 */
    private String businessName;
    /** 业务对象编码 */
    private String businessCode;
    /** 所属业务域ID */
    private Long businessDomainId;
    /** 业务定义 */
    private String businessDefinition;
    /** 适用场景 */
    private String applicableScenarios;
    /** 责任部门ID */
    private Long ownerDeptId;
    /** 责任人用户ID */
    private Long ownerUserId;
    /** 责任人姓名（冗余列，供列表/详情直接展示） */
    private String ownerUserName;
    /** 数据管家用户ID */
    private Long stewardUserId;
    /** IT支持人员用户ID */
    private Long itSupportUserId;
    /** 资产分级 */
    private String assetLevel;
    /** 资产状态 */
    private String status;
    /** 访问次数 */
    private Long visitCount;
    /** 质量评分 */
    private BigDecimal qualityScore;
    /** 信任评分 */
    private BigDecimal trustScore;
    /** 最近访问时间 */
    private String lastVisitTime;
    /** 最近更新时间 */
    private String lastUpdatedTime;

    // ===== P0-1 详情契约补全（2026-11-07）=====
    /** 所属业务域名称（Mapper 标量子查询带出） */
    private String domainName;
    /** 发布状态（= UPPER(status)，兼容前端既有字段名） */
    private String publishStatus;
    /** 归属部门名称（取权属表 HOLDING_DEPT_NAME，无记录为 null） */
    private String ownerDeptName;
    /** 数据管家姓名（暂无数据来源，固定 null；二期补冗余列） */
    private String stewardUserName;
    /** 认领状态（权属表 OWNERSHIP_STATUS，无记录为 UNCLAIMED） */
    private String ownershipStatus;
    /** 关联物理表数量（= mappedTables.size()） */
    private Integer tableCount;
    /** 关联 API 数量（= mappedApis.size()） */
    private Integer apiCount;

    /** 关联标签列表 */
    private List<AssetTag> tags;
    /** 关联映射表列表 */
    private List<BusinessObjectTable> mappedTables;
    /** 关联映射API列表 */
    private List<BusinessObjectApi> mappedApis;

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

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessCode() { return businessCode; }
    public void setBusinessCode(String businessCode) { this.businessCode = businessCode; }

    public Long getBusinessDomainId() { return businessDomainId; }
    public void setBusinessDomainId(Long businessDomainId) { this.businessDomainId = businessDomainId; }

    public String getBusinessDefinition() { return businessDefinition; }
    public void setBusinessDefinition(String businessDefinition) { this.businessDefinition = businessDefinition; }

    public String getApplicableScenarios() { return applicableScenarios; }
    public void setApplicableScenarios(String applicableScenarios) { this.applicableScenarios = applicableScenarios; }

    public Long getOwnerDeptId() { return ownerDeptId; }
    public void setOwnerDeptId(Long ownerDeptId) { this.ownerDeptId = ownerDeptId; }

    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }

    public String getOwnerUserName() { return ownerUserName; }
    public void setOwnerUserName(String ownerUserName) { this.ownerUserName = ownerUserName; }

    public Long getStewardUserId() { return stewardUserId; }
    public void setStewardUserId(Long stewardUserId) { this.stewardUserId = stewardUserId; }

    public Long getItSupportUserId() { return itSupportUserId; }
    public void setItSupportUserId(Long itSupportUserId) { this.itSupportUserId = itSupportUserId; }

    public String getAssetLevel() { return assetLevel; }
    public void setAssetLevel(String assetLevel) { this.assetLevel = assetLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getVisitCount() { return visitCount; }
    public void setVisitCount(Long visitCount) { this.visitCount = visitCount; }

    public BigDecimal getQualityScore() { return qualityScore; }
    public void setQualityScore(BigDecimal qualityScore) { this.qualityScore = qualityScore; }

    public BigDecimal getTrustScore() { return trustScore; }
    public void setTrustScore(BigDecimal trustScore) { this.trustScore = trustScore; }

    public String getLastVisitTime() { return lastVisitTime; }
    public void setLastVisitTime(String lastVisitTime) { this.lastVisitTime = lastVisitTime; }

    public String getLastUpdatedTime() { return lastUpdatedTime; }
    public void setLastUpdatedTime(String lastUpdatedTime) { this.lastUpdatedTime = lastUpdatedTime; }

    public List<AssetTag> getTags() { return tags; }
    public void setTags(List<AssetTag> tags) { this.tags = tags; }

    public List<BusinessObjectTable> getMappedTables() { return mappedTables; }
    public void setMappedTables(List<BusinessObjectTable> mappedTables) { this.mappedTables = mappedTables; }

    public List<BusinessObjectApi> getMappedApis() { return mappedApis; }
    public void setMappedApis(List<BusinessObjectApi> mappedApis) { this.mappedApis = mappedApis; }

    // ===== P0-1 详情契约补全 =====
    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getPublishStatus() { return publishStatus; }
    public void setPublishStatus(String publishStatus) { this.publishStatus = publishStatus; }

    public String getOwnerDeptName() { return ownerDeptName; }
    public void setOwnerDeptName(String ownerDeptName) { this.ownerDeptName = ownerDeptName; }

    public String getStewardUserName() { return stewardUserName; }
    public void setStewardUserName(String stewardUserName) { this.stewardUserName = stewardUserName; }

    public String getOwnershipStatus() { return ownershipStatus; }
    public void setOwnershipStatus(String ownershipStatus) { this.ownershipStatus = ownershipStatus; }

    public Integer getTableCount() { return tableCount; }
    public void setTableCount(Integer tableCount) { this.tableCount = tableCount; }

    public Integer getApiCount() { return apiCount; }
    public void setApiCount(Integer apiCount) { this.apiCount = apiCount; }
}
