package avicit.form.datagovernance.dto;

import avicit.form.datagovernance.entity.AssetTag;
import avicit.form.datagovernance.entity.BusinessObjectApi;
import avicit.form.datagovernance.entity.BusinessObjectTable;

import java.math.BigDecimal;
import java.util.List;

/**
 * 资产 360° 视图 VO
 *
 * <p>资产详情的综合视图，聚合基本信息、质量摘要、安全摘要、血缘摘要、使用统计、
 * 标签列表、映射表列表、映射API列表，用于资产详情页的全方位展示。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class Asset360ViewVO {

    // ==================== 基本信息 ====================

    /** 主键 ID */
    private Long id;
    /** 业务对象名称 */
    private String businessName;
    /** 业务对象编码 */
    private String businessCode;
    /** 所属业务域ID */
    private Long businessDomainId;
    /** 所属业务域名称（JOIN 获取） */
    private String businessDomainName;
    /** 业务定义 */
    private String businessDefinition;
    /** 适用场景 */
    private String applicableScenarios;
    /** 资产分级 */
    private String assetLevel;
    /** 资产状态 */
    private String status;
    /** 责任人姓名（JOIN 获取） */
    private String ownerUserName;
    /** 质量评分 */
    private BigDecimal qualityScore;
    /** 信任评分 */
    private BigDecimal trustScore;
    /** 访问次数 */
    private Long visitCount;
    /** 最近访问时间 */
    private String lastVisitTime;
    /** 最近更新时间 */
    private String lastUpdatedTime;

    // ==================== 质量摘要 ====================

    /** 质量摘要 */
    private QualitySummary qualitySummary;
    /** 安全摘要 */
    private SecuritySummary securitySummary;
    /** 血缘摘要 */
    private LineageSummary lineageSummary;
    /** 使用统计 */
    private UsageStats usageStats;

    // ==================== 关联列表 ====================

    /** 关联标签列表 */
    private List<AssetTag> tags;
    /** 关联映射表列表 */
    private List<BusinessObjectTable> mappedTables;
    /** 关联映射API列表 */
    private List<BusinessObjectApi> mappedApis;

    /**
     * 质量摘要
     */
    public static class QualitySummary {
        /** 综合质量评分 */
        private BigDecimal overallScore;
        /** 关联质量规则数 */
        private Integer ruleCount;
        /** 规则通过率（0-100） */
        private BigDecimal passRate;
        /** 待处理质量问题数 */
        private Integer issueCount;

        public BigDecimal getOverallScore() { return overallScore; }
        public void setOverallScore(BigDecimal overallScore) { this.overallScore = overallScore; }

        public Integer getRuleCount() { return ruleCount; }
        public void setRuleCount(Integer ruleCount) { this.ruleCount = ruleCount; }

        public BigDecimal getPassRate() { return passRate; }
        public void setPassRate(BigDecimal passRate) { this.passRate = passRate; }

        public Integer getIssueCount() { return issueCount; }
        public void setIssueCount(Integer issueCount) { this.issueCount = issueCount; }
    }

    /**
     * 安全摘要
     */
    public static class SecuritySummary {
        /** 安全分级 */
        private String securityLevel;
        /** 风险项数量 */
        private Integer riskCount;
        /** 脱敏策略数量 */
        private Integer maskPolicyCount;

        public String getSecurityLevel() { return securityLevel; }
        public void setSecurityLevel(String securityLevel) { this.securityLevel = securityLevel; }

        public Integer getRiskCount() { return riskCount; }
        public void setRiskCount(Integer riskCount) { this.riskCount = riskCount; }

        public Integer getMaskPolicyCount() { return maskPolicyCount; }
        public void setMaskPolicyCount(Integer maskPolicyCount) { this.maskPolicyCount = maskPolicyCount; }
    }

    /**
     * 血缘摘要
     */
    public static class LineageSummary {
        /** 上游依赖数量 */
        private Integer upstreamCount;
        /** 下游依赖数量 */
        private Integer downstreamCount;
        /** 表间血缘关系数量 */
        private Integer tableRelationCount;

        public Integer getUpstreamCount() { return upstreamCount; }
        public void setUpstreamCount(Integer upstreamCount) { this.upstreamCount = upstreamCount; }

        public Integer getDownstreamCount() { return downstreamCount; }
        public void setDownstreamCount(Integer downstreamCount) { this.downstreamCount = downstreamCount; }

        public Integer getTableRelationCount() { return tableRelationCount; }
        public void setTableRelationCount(Integer tableRelationCount) { this.tableRelationCount = tableRelationCount; }
    }

    /**
     * 使用统计
     */
    public static class UsageStats {
        /** 访问次数 */
        private Long visitCount;
        /** API调用次数 */
        private Long apiCallCount;
        /** 订阅数量 */
        private Integer subscriptionCount;
        /** 收藏数量 */
        private Integer favoriteCount;

        public Long getVisitCount() { return visitCount; }
        public void setVisitCount(Long visitCount) { this.visitCount = visitCount; }

        public Long getApiCallCount() { return apiCallCount; }
        public void setApiCallCount(Long apiCallCount) { this.apiCallCount = apiCallCount; }

        public Integer getSubscriptionCount() { return subscriptionCount; }
        public void setSubscriptionCount(Integer subscriptionCount) { this.subscriptionCount = subscriptionCount; }

        public Integer getFavoriteCount() { return favoriteCount; }
        public void setFavoriteCount(Integer favoriteCount) { this.favoriteCount = favoriteCount; }
    }

    // ==================== getters/setters ====================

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

    public String getBusinessDefinition() { return businessDefinition; }
    public void setBusinessDefinition(String businessDefinition) { this.businessDefinition = businessDefinition; }

    public String getApplicableScenarios() { return applicableScenarios; }
    public void setApplicableScenarios(String applicableScenarios) { this.applicableScenarios = applicableScenarios; }

    public String getAssetLevel() { return assetLevel; }
    public void setAssetLevel(String assetLevel) { this.assetLevel = assetLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOwnerUserName() { return ownerUserName; }
    public void setOwnerUserName(String ownerUserName) { this.ownerUserName = ownerUserName; }

    public BigDecimal getQualityScore() { return qualityScore; }
    public void setQualityScore(BigDecimal qualityScore) { this.qualityScore = qualityScore; }

    public BigDecimal getTrustScore() { return trustScore; }
    public void setTrustScore(BigDecimal trustScore) { this.trustScore = trustScore; }

    public Long getVisitCount() { return visitCount; }
    public void setVisitCount(Long visitCount) { this.visitCount = visitCount; }

    public String getLastVisitTime() { return lastVisitTime; }
    public void setLastVisitTime(String lastVisitTime) { this.lastVisitTime = lastVisitTime; }

    public String getLastUpdatedTime() { return lastUpdatedTime; }
    public void setLastUpdatedTime(String lastUpdatedTime) { this.lastUpdatedTime = lastUpdatedTime; }

    public QualitySummary getQualitySummary() { return qualitySummary; }
    public void setQualitySummary(QualitySummary qualitySummary) { this.qualitySummary = qualitySummary; }

    public SecuritySummary getSecuritySummary() { return securitySummary; }
    public void setSecuritySummary(SecuritySummary securitySummary) { this.securitySummary = securitySummary; }

    public LineageSummary getLineageSummary() { return lineageSummary; }
    public void setLineageSummary(LineageSummary lineageSummary) { this.lineageSummary = lineageSummary; }

    public UsageStats getUsageStats() { return usageStats; }
    public void setUsageStats(UsageStats usageStats) { this.usageStats = usageStats; }

    public List<AssetTag> getTags() { return tags; }
    public void setTags(List<AssetTag> tags) { this.tags = tags; }

    public List<BusinessObjectTable> getMappedTables() { return mappedTables; }
    public void setMappedTables(List<BusinessObjectTable> mappedTables) { this.mappedTables = mappedTables; }

    public List<BusinessObjectApi> getMappedApis() { return mappedApis; }
    public void setMappedApis(List<BusinessObjectApi> mappedApis) { this.mappedApis = mappedApis; }
}
