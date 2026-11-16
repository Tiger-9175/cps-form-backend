package avicit.form.datagovernance.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 业务对象 - 业务端卡片 VO
 *
 * <p>用于业务门户/资产广场的卡片展示，字段精简并聚合 API 数量与标签名列表。
 * 其中 businessDomainName、ownerUserName、apiCount、tags 为聚合计算字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObjectCardVO {

    /** 主键 ID */
    private Long id;
    /** 业务对象名称 */
    private String businessName;
    /** 所属业务域名称（JOIN DG_BUSINESS_DOMAIN 获取） */
    private String businessDomainName;
    /** 资产分级 */
    private String assetLevel;
    /** 质量评分 */
    private BigDecimal qualityScore;
    /** 访问次数 */
    private Long visitCount;
    /** 责任人姓名（JOIN DG_SYS_USER 获取） */
    private String ownerUserName;
    /** 关联API数量（聚合统计） */
    private Integer apiCount;
    /** 标签名称列表（聚合 ASSET_TAG 关联查询） */
    private List<String> tags;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessDomainName() { return businessDomainName; }
    public void setBusinessDomainName(String businessDomainName) { this.businessDomainName = businessDomainName; }

    public String getAssetLevel() { return assetLevel; }
    public void setAssetLevel(String assetLevel) { this.assetLevel = assetLevel; }

    public BigDecimal getQualityScore() { return qualityScore; }
    public void setQualityScore(BigDecimal qualityScore) { this.qualityScore = qualityScore; }

    public Long getVisitCount() { return visitCount; }
    public void setVisitCount(Long visitCount) { this.visitCount = visitCount; }

    public String getOwnerUserName() { return ownerUserName; }
    public void setOwnerUserName(String ownerUserName) { this.ownerUserName = ownerUserName; }

    public Integer getApiCount() { return apiCount; }
    public void setApiCount(Integer apiCount) { this.apiCount = apiCount; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
}
