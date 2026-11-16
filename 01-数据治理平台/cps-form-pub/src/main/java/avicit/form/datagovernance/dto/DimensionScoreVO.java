package avicit.form.datagovernance.dto;

import java.math.BigDecimal;

/**
 * 维度得分 VO
 */
public class DimensionScoreVO {

    private String code;
    private String name;
    private BigDecimal score;
    private Integer weight;

    public DimensionScoreVO() {}

    public DimensionScoreVO(String code, String name, BigDecimal score, Integer weight) {
        this.code = code;
        this.name = name;
        this.score = score;
        this.weight = weight;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public Integer getWeight() { return weight; }
    public void setWeight(Integer weight) { this.weight = weight; }
}
