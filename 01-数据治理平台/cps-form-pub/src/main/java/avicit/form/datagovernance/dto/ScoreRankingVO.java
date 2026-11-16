package avicit.form.datagovernance.dto;

import java.math.BigDecimal;

/**
 * 评分排名 VO
 */
public class ScoreRankingVO {

    private Integer rank;
    private Integer prevRank;
    private String orgCode;
    private String orgName;
    private String orgPath;
    private BigDecimal score;
    private String grade;
    private Integer tableCount;

    public Integer getRank() { return rank; }
    public void setRank(Integer rank) { this.rank = rank; }
    public Integer getPrevRank() { return prevRank; }
    public void setPrevRank(Integer prevRank) { this.prevRank = prevRank; }
    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }
    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }
    public String getOrgPath() { return orgPath; }
    public void setOrgPath(String orgPath) { this.orgPath = orgPath; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public Integer getTableCount() { return tableCount; }
    public void setTableCount(Integer tableCount) { this.tableCount = tableCount; }
}
