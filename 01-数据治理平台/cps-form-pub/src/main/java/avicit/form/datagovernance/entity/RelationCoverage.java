package avicit.form.datagovernance.entity;

/**
 * 关系覆盖率统计实体
 * 用于数据资产健康度评估
 *
 * @author datagovernance Team
 */
public class RelationCoverage {

    private Long configuredCount;
    private Long estimatedTotal;

    public Long getConfiguredCount() { return configuredCount; }
    public void setConfiguredCount(Long configuredCount) { this.configuredCount = configuredCount; }

    public Long getEstimatedTotal() { return estimatedTotal; }
    public void setEstimatedTotal(Long estimatedTotal) { this.estimatedTotal = estimatedTotal; }
}
