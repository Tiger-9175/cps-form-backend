package avicit.form.datagovernance.dto;

import java.math.BigDecimal;

/**
 * 资产盘点统计 VO
 *
 * <p>资产盘点页面的总览统计视图对象，记录资产总数、各级别数量、已打标数、已确权数、平均质量分。
 * 字段与 ASSET_INVENTORY_SNAPSHOT 表的统计列一一对应（不含快照元信息字段）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetInventoryStatsVO {

    /** 资产总数 */
    private Long totalCount;
    /** 核心资产数 */
    private Long coreCount;
    /** 重要资产数 */
    private Long importantCount;
    /** 普通资产数 */
    private Long normalCount;
    /** 待分级资产数 */
    private Long pendingCount;
    /** 已打标资产数 */
    private Long taggedCount;
    /** 已确权资产数 */
    private Long ownershipCount;
    /** 平均质量评分 */
    private BigDecimal avgQualityScore;

    public Long getTotalCount() { return totalCount; }
    public void setTotalCount(Long totalCount) { this.totalCount = totalCount; }

    public Long getCoreCount() { return coreCount; }
    public void setCoreCount(Long coreCount) { this.coreCount = coreCount; }

    public Long getImportantCount() { return importantCount; }
    public void setImportantCount(Long importantCount) { this.importantCount = importantCount; }

    public Long getNormalCount() { return normalCount; }
    public void setNormalCount(Long normalCount) { this.normalCount = normalCount; }

    public Long getPendingCount() { return pendingCount; }
    public void setPendingCount(Long pendingCount) { this.pendingCount = pendingCount; }

    public Long getTaggedCount() { return taggedCount; }
    public void setTaggedCount(Long taggedCount) { this.taggedCount = taggedCount; }

    public Long getOwnershipCount() { return ownershipCount; }
    public void setOwnershipCount(Long ownershipCount) { this.ownershipCount = ownershipCount; }

    public BigDecimal getAvgQualityScore() { return avgQualityScore; }
    public void setAvgQualityScore(BigDecimal avgQualityScore) { this.avgQualityScore = avgQualityScore; }
}
