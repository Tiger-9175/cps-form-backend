package avicit.form.datagovernance.dto;

/**
 * 分类分级 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ClassificationGradeUpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 分级编码:PUBLIC/INTERNAL/SECRET/CONFIDENTIAL/TOP_SECRET */
    private String gradeCode;

    /** 分级名 */
    private String gradeName;

    /** 等级数值 */
    private Integer gradeLevel;

    /** 风险描述 */
    private String riskDesc;

    /** 颜色 */
    private String color;

    /** 排序 */
    private Integer sortOrder;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getGradeCode() { return gradeCode; }
    public void setGradeCode(String gradeCode) { this.gradeCode = gradeCode; }

    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) { this.gradeName = gradeName; }

    public Integer getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(Integer gradeLevel) { this.gradeLevel = gradeLevel; }

    public String getRiskDesc() { return riskDesc; }
    public void setRiskDesc(String riskDesc) { this.riskDesc = riskDesc; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

}