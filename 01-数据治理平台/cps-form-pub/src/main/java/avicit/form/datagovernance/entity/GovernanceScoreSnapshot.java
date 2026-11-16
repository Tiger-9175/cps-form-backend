package avicit.form.datagovernance.entity;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 治理评分快照实体（V2.0 — 组织层级版本）
 * <p>
 * 每次评分计算生成一条快照，包含6个维度得分和关联的组织信息。
 * 支持多级组织聚合（GLOBAL / DEPT / OFFICE / SECTION）。
 * 通过 TABLE_BUSINESS_META.OWNER_DEPT + V_HR_ORG_REF 获取组织归属。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.5.0
 */
public class GovernanceScoreSnapshot {

    private Long id;
    private Date snapshotDate;
    private String snapshotType;

    /** 组织编码（NULL=全局，非NULL=指定组织） */
    private String orgCode;
    /** 组织名称（快照时点冗余，防HR变更失真） */
    private String orgName;
    /** 聚合层级：GLOBAL/DEPT/OFFICE/SECTION */
    private String orgLevel;
    /** 组织完整路径（如：财务部/核算办/应收科） */
    private String orgPath;

    /** 总分 [0-100] */
    private BigDecimal totalScore;
    /** 等级：A/B/C/D/E */
    private String scoreGrade;

    /** 维度1：数据质量 */
    private BigDecimal dimQuality;
    /** 维度2：关系完整性 */
    private BigDecimal dimRelation;
    /** 维度3：标准合规 */
    private BigDecimal dimStandard;
    /** 维度4：分类分级覆盖 */
    private BigDecimal dimClassify;
    /** 维度5：资产完整度 */
    private BigDecimal dimAsset;
    /** 维度6：变更健康度 */
    private BigDecimal dimChange;

    /** 待处理质量问题数 */
    private Integer qualityOpenCnt;
    /** 总表数 */
    private Integer tableTotalCnt;
    /** 关系覆盖表数 */
    private Integer tableCoveredCnt;
    /** 已分类字段数 */
    private Integer fieldClassifyCnt;
    /** 总字段数 */
    private Integer fieldTotalCnt;
    /** 改进建议总数 */
    private Integer improvementTotal;
    /** 已完成改进数 */
    private Integer improvementDone;
    private Date createTime;

    // ==================== Getter/Setter ====================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Date getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(Date snapshotDate) { this.snapshotDate = snapshotDate; }

    public String getSnapshotType() { return snapshotType; }
    public void setSnapshotType(String snapshotType) { this.snapshotType = snapshotType; }

    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }

    public String getOrgLevel() { return orgLevel; }
    public void setOrgLevel(String orgLevel) { this.orgLevel = orgLevel; }

    public String getOrgPath() { return orgPath; }
    public void setOrgPath(String orgPath) { this.orgPath = orgPath; }

    public BigDecimal getTotalScore() { return totalScore; }
    public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }

    public String getScoreGrade() { return scoreGrade; }
    public void setScoreGrade(String scoreGrade) { this.scoreGrade = scoreGrade; }

    public BigDecimal getDimQuality() { return dimQuality; }
    public void setDimQuality(BigDecimal dimQuality) { this.dimQuality = dimQuality; }

    public BigDecimal getDimRelation() { return dimRelation; }
    public void setDimRelation(BigDecimal dimRelation) { this.dimRelation = dimRelation; }

    public BigDecimal getDimStandard() { return dimStandard; }
    public void setDimStandard(BigDecimal dimStandard) { this.dimStandard = dimStandard; }

    public BigDecimal getDimClassify() { return dimClassify; }
    public void setDimClassify(BigDecimal dimClassify) { this.dimClassify = dimClassify; }

    public BigDecimal getDimAsset() { return dimAsset; }
    public void setDimAsset(BigDecimal dimAsset) { this.dimAsset = dimAsset; }

    public BigDecimal getDimChange() { return dimChange; }
    public void setDimChange(BigDecimal dimChange) { this.dimChange = dimChange; }

    public Integer getQualityOpenCnt() { return qualityOpenCnt; }
    public void setQualityOpenCnt(Integer qualityOpenCnt) { this.qualityOpenCnt = qualityOpenCnt; }

    public Integer getTableTotalCnt() { return tableTotalCnt; }
    public void setTableTotalCnt(Integer tableTotalCnt) { this.tableTotalCnt = tableTotalCnt; }

    public Integer getTableCoveredCnt() { return tableCoveredCnt; }
    public void setTableCoveredCnt(Integer tableCoveredCnt) { this.tableCoveredCnt = tableCoveredCnt; }

    public Integer getFieldClassifyCnt() { return fieldClassifyCnt; }
    public void setFieldClassifyCnt(Integer fieldClassifyCnt) { this.fieldClassifyCnt = fieldClassifyCnt; }

    public Integer getFieldTotalCnt() { return fieldTotalCnt; }
    public void setFieldTotalCnt(Integer fieldTotalCnt) { this.fieldTotalCnt = fieldTotalCnt; }

    public Integer getImprovementTotal() { return improvementTotal; }
    public void setImprovementTotal(Integer improvementTotal) { this.improvementTotal = improvementTotal; }

    public Integer getImprovementDone() { return improvementDone; }
    public void setImprovementDone(Integer improvementDone) { this.improvementDone = improvementDone; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
