package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 行为基线实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class BehaviorBaseline implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 用户ID */
    private String userId;
    /** 基线类型 */
    private String baselineType;
    /** 时间范围开始 */
    private String timeRangeStart;
    /** 时间范围结束 */
    private String timeRangeEnd;
    /** 平均查询次数 */
    private Double avgQueryCount;
    /** 平均数据量 */
    private Double avgDataVolume;
    /** 平均表数 */
    private Double avgTableCount;
    /** 工作日模式 */
    private String weekdayPattern;
    /** 更新时间 */
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getBaselineType() { return baselineType; }
    public void setBaselineType(String baselineType) { this.baselineType = baselineType; }

    public String getTimeRangeStart() { return timeRangeStart; }
    public void setTimeRangeStart(String timeRangeStart) { this.timeRangeStart = timeRangeStart; }

    public String getTimeRangeEnd() { return timeRangeEnd; }
    public void setTimeRangeEnd(String timeRangeEnd) { this.timeRangeEnd = timeRangeEnd; }

    public Double getAvgQueryCount() { return avgQueryCount; }
    public void setAvgQueryCount(Double avgQueryCount) { this.avgQueryCount = avgQueryCount; }

    public Double getAvgDataVolume() { return avgDataVolume; }
    public void setAvgDataVolume(Double avgDataVolume) { this.avgDataVolume = avgDataVolume; }

    public Double getAvgTableCount() { return avgTableCount; }
    public void setAvgTableCount(Double avgTableCount) { this.avgTableCount = avgTableCount; }

    public String getWeekdayPattern() { return weekdayPattern; }
    public void setWeekdayPattern(String weekdayPattern) { this.weekdayPattern = weekdayPattern; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
