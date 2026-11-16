package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据剖析列结果实体
 *
 * @author datagovernance Team
 */
public class ProfilingColumnResult extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 任务ID */
    private Long taskId;
    /** 列名 */
    private String columnName;
    /** 数据类型 */
    private String dataType;
    /** 总数 */
    private Long totalCount;
    /** 去重数 */
    private Long distinctCount;
    /** 空值数 */
    private Long nullCount;
    /** 空值率 */
    private Double nullRate;
    /** 零值数 */
    private Long zeroCount;
    /** 零值率 */
    private Double zeroRate;
    /** 空白数 */
    private Long emptyCount;
    /** 空白率 */
    private Double emptyRate;
    /** 最小值 */
    private String minValue;
    /** 最大值 */
    private String maxValue;
    /** 平均值 */
    private Double avgValue;
    /** 中位数 */
    private Double medianValue;
    /** 标准差 */
    private Double stddevValue;
    /** 高频值 */
    private String topValues;
    /** 模式匹配 */
    private String patternMatch;
    /** 模式匹配率 */
    private Double patternRate;
    /** 异常值数 */
    private Long outlierCount;
    /** 质量评分 */
    private Double qualityScore;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public Long getTotalCount() { return totalCount; }
    public void setTotalCount(Long totalCount) { this.totalCount = totalCount; }

    public Long getDistinctCount() { return distinctCount; }
    public void setDistinctCount(Long distinctCount) { this.distinctCount = distinctCount; }

    public Long getNullCount() { return nullCount; }
    public void setNullCount(Long nullCount) { this.nullCount = nullCount; }

    public Double getNullRate() { return nullRate; }
    public void setNullRate(Double nullRate) { this.nullRate = nullRate; }

    public Long getZeroCount() { return zeroCount; }
    public void setZeroCount(Long zeroCount) { this.zeroCount = zeroCount; }

    public Double getZeroRate() { return zeroRate; }
    public void setZeroRate(Double zeroRate) { this.zeroRate = zeroRate; }

    public Long getEmptyCount() { return emptyCount; }
    public void setEmptyCount(Long emptyCount) { this.emptyCount = emptyCount; }

    public Double getEmptyRate() { return emptyRate; }
    public void setEmptyRate(Double emptyRate) { this.emptyRate = emptyRate; }

    public String getMinValue() { return minValue; }
    public void setMinValue(String minValue) { this.minValue = minValue; }

    public String getMaxValue() { return maxValue; }
    public void setMaxValue(String maxValue) { this.maxValue = maxValue; }

    public Double getAvgValue() { return avgValue; }
    public void setAvgValue(Double avgValue) { this.avgValue = avgValue; }

    public Double getMedianValue() { return medianValue; }
    public void setMedianValue(Double medianValue) { this.medianValue = medianValue; }

    public Double getStddevValue() { return stddevValue; }
    public void setStddevValue(Double stddevValue) { this.stddevValue = stddevValue; }

    public String getTopValues() { return topValues; }
    public void setTopValues(String topValues) { this.topValues = topValues; }

    public String getPatternMatch() { return patternMatch; }
    public void setPatternMatch(String patternMatch) { this.patternMatch = patternMatch; }

    public Double getPatternRate() { return patternRate; }
    public void setPatternRate(Double patternRate) { this.patternRate = patternRate; }

    public Long getOutlierCount() { return outlierCount; }
    public void setOutlierCount(Long outlierCount) { this.outlierCount = outlierCount; }

    public Double getQualityScore() { return qualityScore; }
    public void setQualityScore(Double qualityScore) { this.qualityScore = qualityScore; }
}
