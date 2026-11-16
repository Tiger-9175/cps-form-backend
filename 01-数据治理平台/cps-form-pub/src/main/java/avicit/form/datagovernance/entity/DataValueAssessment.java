package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据价值评估实体
 *
 * @author datagovernance Team
 */
public class DataValueAssessment extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 数据对象类型 */
    private String dataObjectType;
    /** 数据对象ID */
    private Long dataObjectId;
    /** 数据对象名称 */
    private String dataObjectName;
    /** 完整性评分 */
    private Double completenessScore;
    /** 准确性评分 */
    private Double accuracyScore;
    /** 时效性评分 */
    private Double timelinessScore;
    /** 一致性评分 */
    private Double consistencyScore;
    /** 可用性评分 */
    private Double usabilityScore;
    /** 业务系数 */
    private Double businessCoefficient;
    /** 总价值评分 */
    private Double totalValueScore;
    /** 价值等级 */
    private String valueLevel;
    /** 评估周期 */
    private String assessPeriod;
    /** 评估人 */
    private String assessBy;
    /** 评估时间 */
    private String assessTime;
    /** 详情 */
    private String detail;

    public String getDataObjectType() { return dataObjectType; }
    public void setDataObjectType(String dataObjectType) { this.dataObjectType = dataObjectType; }

    public Long getDataObjectId() { return dataObjectId; }
    public void setDataObjectId(Long dataObjectId) { this.dataObjectId = dataObjectId; }

    public String getDataObjectName() { return dataObjectName; }
    public void setDataObjectName(String dataObjectName) { this.dataObjectName = dataObjectName; }

    public Double getCompletenessScore() { return completenessScore; }
    public void setCompletenessScore(Double completenessScore) { this.completenessScore = completenessScore; }

    public Double getAccuracyScore() { return accuracyScore; }
    public void setAccuracyScore(Double accuracyScore) { this.accuracyScore = accuracyScore; }

    public Double getTimelinessScore() { return timelinessScore; }
    public void setTimelinessScore(Double timelinessScore) { this.timelinessScore = timelinessScore; }

    public Double getConsistencyScore() { return consistencyScore; }
    public void setConsistencyScore(Double consistencyScore) { this.consistencyScore = consistencyScore; }

    public Double getUsabilityScore() { return usabilityScore; }
    public void setUsabilityScore(Double usabilityScore) { this.usabilityScore = usabilityScore; }

    public Double getBusinessCoefficient() { return businessCoefficient; }
    public void setBusinessCoefficient(Double businessCoefficient) { this.businessCoefficient = businessCoefficient; }

    public Double getTotalValueScore() { return totalValueScore; }
    public void setTotalValueScore(Double totalValueScore) { this.totalValueScore = totalValueScore; }

    public String getValueLevel() { return valueLevel; }
    public void setValueLevel(String valueLevel) { this.valueLevel = valueLevel; }

    public String getAssessPeriod() { return assessPeriod; }
    public void setAssessPeriod(String assessPeriod) { this.assessPeriod = assessPeriod; }

    public String getAssessBy() { return assessBy; }
    public void setAssessBy(String assessBy) { this.assessBy = assessBy; }

    public String getAssessTime() { return assessTime; }
    public void setAssessTime(String assessTime) { this.assessTime = assessTime; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
}
