package avicit.form.datagovernance.dto;

import java.math.BigDecimal;

/**
 * 业务对象 - 列表展示 VO
 *
 * <p>精简字段视图对象，用于资产目录列表页展示。
 * 其中 businessDomainName、ownerUserName 为 JOIN 查询冗余字段，需在 SQL 中以别名映射。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObjectVO {

    /** 主键 ID */
    private Long id;
    /** 业务对象名称 */
    private String businessName;
    /** 业务对象编码 */
    private String businessCode;
    /** 所属业务域ID */
    private Long businessDomainId;
    /** 所属业务域名称（JOIN DG_BUSINESS_DOMAIN 获取） */
    private String businessDomainName;
    /** 资产分级 */
    private String assetLevel;
    /** 资产状态 */
    private String status;
    /** 责任人姓名（JOIN DG_SYS_USER 获取） */
    private String ownerUserName;
    /** 质量评分 */
    private BigDecimal qualityScore;
    /** 访问次数 */
    private Long visitCount;
    /** 更新时间（yyyy-MM-dd HH:mm:ss） */
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessCode() { return businessCode; }
    public void setBusinessCode(String businessCode) { this.businessCode = businessCode; }

    public Long getBusinessDomainId() { return businessDomainId; }
    public void setBusinessDomainId(Long businessDomainId) { this.businessDomainId = businessDomainId; }

    public String getBusinessDomainName() { return businessDomainName; }
    public void setBusinessDomainName(String businessDomainName) { this.businessDomainName = businessDomainName; }

    public String getAssetLevel() { return assetLevel; }
    public void setAssetLevel(String assetLevel) { this.assetLevel = assetLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOwnerUserName() { return ownerUserName; }
    public void setOwnerUserName(String ownerUserName) { this.ownerUserName = ownerUserName; }

    public BigDecimal getQualityScore() { return qualityScore; }
    public void setQualityScore(BigDecimal qualityScore) { this.qualityScore = qualityScore; }

    public Long getVisitCount() { return visitCount; }
    public void setVisitCount(Long visitCount) { this.visitCount = visitCount; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
