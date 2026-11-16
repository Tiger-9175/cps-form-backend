package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据分级定义实体 (CLASSIFICATION_GRADE)
 * 国家保密法 5 级制：公开/内部/秘密/机密/绝密
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime 等公共字段。</p>
 *
 * @author datagovernance Team
 */
public class ClassificationGrade extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 分级编码：PUBLIC/INTERNAL/SECRET/CONFIDENTIAL/TOP_SECRET */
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

    public String getGradeCode() { return gradeCode; }
    public void setGradeCode(String gradeCode) { this.gradeCode = gradeCode; }

    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) { this.gradeName = gradeName; }

    public Integer getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(Integer gradeLevel) { this.gradeLevel = gradeLevel; }

    /** 别名方法，与 getGradeLevel() 等价，供 PermissionEngineService 调用 */
    public Integer getLevelValue() { return gradeLevel; }

    public String getRiskDesc() { return riskDesc; }
    public void setRiskDesc(String riskDesc) { this.riskDesc = riskDesc; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
