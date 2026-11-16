package avicit.form.datagovernance.entity;

import java.math.BigDecimal;

/**
 * 评分维度明细实体
 * <p>
 * 每条记录对应一个评分维度的详细信息，包含指标明细和低分原因。
 * 1:N 关联 GOVERNANCE_SCORE_SNAPSHOT。
 * </p>
 *
 * @author OracleTrac Team
 * @since V3.5.0
 */
public class GovernanceScoreDetail {

    private Long id;
    /** 关联快照ID */
    private Long snapshotId;
    /** 维度编码：QUALITY/RELATION/STANDARD/CLASSIFY/ASSET/CHANGE */
    private String dimCode;
    /** 维度得分 */
    private BigDecimal dimScore;
    /** 维度权重 */
    private BigDecimal dimWeight;
    /** 维度内指标明细 JSON */
    private String metricJson;
    /** 低分原因 JSON */
    private String issueJson;
    /** 改进建议文字 */
    private String suggestion;

    // ==================== Getter/Setter ====================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSnapshotId() { return snapshotId; }
    public void setSnapshotId(Long snapshotId) { this.snapshotId = snapshotId; }

    public String getDimCode() { return dimCode; }
    public void setDimCode(String dimCode) { this.dimCode = dimCode; }

    public BigDecimal getDimScore() { return dimScore; }
    public void setDimScore(BigDecimal dimScore) { this.dimScore = dimScore; }

    public BigDecimal getDimWeight() { return dimWeight; }
    public void setDimWeight(BigDecimal dimWeight) { this.dimWeight = dimWeight; }

    public String getMetricJson() { return metricJson; }
    public void setMetricJson(String metricJson) { this.metricJson = metricJson; }

    public String getIssueJson() { return issueJson; }
    public void setIssueJson(String issueJson) { this.issueJson = issueJson; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
}
