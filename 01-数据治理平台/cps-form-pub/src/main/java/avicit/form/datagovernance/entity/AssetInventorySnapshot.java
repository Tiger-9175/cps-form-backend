package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

import java.math.BigDecimal;

/**
 * 资产盘点快照实体 (ASSET_INVENTORY_SNAPSHOT)
 *
 * <p>定时或手动触发的资产盘点快照，记录某时刻资产总览统计（各级别数量、已打标数、已确权数、平均质量分等）。
 * 继承 {@link BaseEntity}，自动获得 id/createTime 审计字段（本表仅含 ID 与 CREATE_TIME）。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>snapshotCode ↔ SNAPSHOT_CODE 快照单号</li>
 *   <li>snapshotTime ↔ SNAPSHOT_TIME 快照时间</li>
 *   <li>totalCount ↔ TOTAL_COUNT 资产总数</li>
 *   <li>coreCount/importantCount/normalCount/pendingCount ↔ 各级别数量</li>
 *   <li>taggedCount ↔ TAGGED_COUNT 已打标数</li>
 *   <li>ownershipCount ↔ OWNERSHIP_COUNT 已确权数</li>
 *   <li>avgQualityScore ↔ AVG_QUALITY_SCORE 平均质量分</li>
 *   <li>snapshotData ↔ SNAPSHOT_DATA 快照明细（JSON）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetInventorySnapshot extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 快照单号（唯一） */
    private String snapshotCode;
    /** 快照时间（yyyy-MM-dd HH:mm:ss） */
    private String snapshotTime;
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
    /** 快照明细数据（JSON 串，记录详细分布） */
    private String snapshotData;
    /** 触发方式：manual-手动 / schedule-定时 */
    private String triggeredBy;
    /** 快照描述说明 */
    private String snapshotDesc;

    public String getSnapshotCode() { return snapshotCode; }
    public void setSnapshotCode(String snapshotCode) { this.snapshotCode = snapshotCode; }

    public String getSnapshotTime() { return snapshotTime; }
    public void setSnapshotTime(String snapshotTime) { this.snapshotTime = snapshotTime; }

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

    public String getSnapshotData() { return snapshotData; }
    public void setSnapshotData(String snapshotData) { this.snapshotData = snapshotData; }

    public String getTriggeredBy() { return triggeredBy; }
    public void setTriggeredBy(String triggeredBy) { this.triggeredBy = triggeredBy; }

    public String getSnapshotDesc() { return snapshotDesc; }
    public void setSnapshotDesc(String snapshotDesc) { this.snapshotDesc = snapshotDesc; }
}
