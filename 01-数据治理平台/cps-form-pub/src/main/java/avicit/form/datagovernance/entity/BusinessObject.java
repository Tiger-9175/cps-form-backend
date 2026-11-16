package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.math.BigDecimal;
import java.util.List;

/**
 * 业务对象实体 (BUSINESS_OBJECT)
 *
 * <p>资产目录的核心实体，描述一个可治理的业务数据对象（如"客户主数据"、"订单事实表"等）。
 * 继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * <p><b>字段与数据库列映射</b>（MyBatis map-underscore-to-camel-case 自动映射）：</p>
 * <ul>
 *   <li>businessName ↔ BUSINESS_NAME 业务对象名称</li>
 *   <li>businessCode ↔ BUSINESS_CODE 业务对象编码</li>
 *   <li>businessDomainId ↔ BUSINESS_DOMAIN_ID 所属业务域ID</li>
 *   <li>assetLevel ↔ ASSET_LEVEL 资产分级</li>
 *   <li>qualityScore ↔ QUALITY_SCORE 质量评分</li>
 *   <li>visitCount ↔ VISIT_COUNT 访问次数</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObject extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 业务对象名称 */
    private String businessName;
    /** 业务对象编码（唯一） */
    private String businessCode;
    /** 所属业务域ID（关联 BUSINESS_DOMAIN） */
    private Long businessDomainId;
    /** 所属业务域名称（非数据库字段：由 Mapper 标量子查询带出，供资产目录/盘点列表直接展示） */
    private String domainName;
    /** 业务定义（业务含义描述） */
    private String businessDefinition;
    /** 适用场景 */
    private String applicableScenarios;
    /** 责任部门ID */
    private Long ownerDeptId;
    /** 责任人用户ID */
    private Long ownerUserId;
    /** 责任人姓名（冗余列，与 ownerUserId 同步维护，供列表直接展示） */
    private String ownerUserName;
    /** 数据管家用户ID */
    private Long stewardUserId;
    /** IT支持人员用户ID */
    private Long itSupportUserId;
    /** 资产分级：core-核心 / important-重要 / normal-普通 */
    private String assetLevel;
    /** 资产状态：draft-草稿 / published-已发布 / offline-已下线 */
    private String status;
    /**
     * 关联标签（非数据库字段）
     *
     * <p>由 Service 在列表/目录查询后批量富化（DG_ASSET_TAG_RELATION + DG_ASSET_TAG），
     * 供资产检索打分、打标页标签列展示。</p>
     */
    private List<AssetTag> tags;

    /** 访问次数 */
    private Long visitCount;
    /** 质量评分（0-100） */
    private BigDecimal qualityScore;
    /** 信任评分（0-100） */
    private BigDecimal trustScore;
    /** 最近访问时间（yyyy-MM-dd HH:mm:ss） */
    private String lastVisitTime;
    /** 最近更新时间（yyyy-MM-dd HH:mm:ss） */
    private String lastUpdatedTime;

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessCode() { return businessCode; }
    public void setBusinessCode(String businessCode) { this.businessCode = businessCode; }

    public Long getBusinessDomainId() { return businessDomainId; }
    public void setBusinessDomainId(Long businessDomainId) { this.businessDomainId = businessDomainId; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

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

    public List<AssetTag> getTags() { return tags; }
    public void setTags(List<AssetTag> tags) { this.tags = tags; }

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
}
