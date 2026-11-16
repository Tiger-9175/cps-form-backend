package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 分类分级 - 新增请求 DTO
 *
 * <p>不含 id/createTime/updateTime 等审计字段（由系统自动填充）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ClassificationGradeCreateRequest {

    /** 分级编码:PUBLIC/INTERNAL/SECRET/CONFIDENTIAL/TOP_SECRET */
    @NotNull
    private String gradeCode;

    /** 分级名 */
    @NotNull
    private String gradeName;

    /** 等级数值 */
    private Integer gradeLevel;

    /** 风险描述 */
    private String riskDesc;

    /** 颜色 */
    private String color;

    /** 排序 */
    private Integer sortOrder;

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