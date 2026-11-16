package avicit.form.datagovernance.dto;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 评分总览 VO
 */
public class ScoreSummaryVO {

    private Long snapshotId;
    private String snapshotDate;
    private String orgCode;
    private String orgName;
    private String orgLevel;
    private BigDecimal totalScore;
    private String scoreGrade;
    private String gradeColor;
    private BigDecimal changeFromLast;
    private List<DimensionScoreVO> dimensions;
    private Integer improvementCount;
    private Integer improvementOpen;

    // getter/setter
    public Long getSnapshotId() { return snapshotId; }
    public void setSnapshotId(Long snapshotId) { this.snapshotId = snapshotId; }
    public String getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(String snapshotDate) { this.snapshotDate = snapshotDate; }
    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }
    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
    public String getOrgLevel() { return orgLevel; }
    public void setOrgLevel(String orgLevel) { this.orgLevel = orgLevel; }
    public BigDecimal getTotalScore() { return totalScore; }
    public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }
    public String getScoreGrade() { return scoreGrade; }
    public void setScoreGrade(String scoreGrade) { this.scoreGrade = scoreGrade; }
    public String getGradeColor() { return gradeColor; }
    public void setGradeColor(String gradeColor) { this.gradeColor = gradeColor; }
    public BigDecimal getChangeFromLast() { return changeFromLast; }
    public void setChangeFromLast(BigDecimal changeFromLast) { this.changeFromLast = changeFromLast; }
    public List<DimensionScoreVO> getDimensions() { return dimensions; }
    public void setDimensions(List<DimensionScoreVO> dimensions) { this.dimensions = dimensions; }
    public Integer getImprovementCount() { return improvementCount; }
    public void setImprovementCount(Integer improvementCount) { this.improvementCount = improvementCount; }
    public Integer getImprovementOpen() { return improvementOpen; }
    public void setImprovementOpen(Integer improvementOpen) { this.improvementOpen = improvementOpen; }
}
