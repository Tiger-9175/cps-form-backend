package avicit.form.datagovernance.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 评分趋势 VO
 */
public class ScoreTrendVO {

    private String week;
    private String date;
    private BigDecimal totalScore;
    private String grade;
    private Map<String, BigDecimal> dims;

    public String getWeek() { return week; }
    public void setWeek(String week) { this.week = week; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public BigDecimal getTotalScore() { return totalScore; }
    public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public Map<String, BigDecimal> getDims() { return dims; }
    public void setDims(Map<String, BigDecimal> dims) { this.dims = dims; }
}
