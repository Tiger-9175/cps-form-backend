package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 关系覆盖率统计实体
 * 用于数据资产健康度评估
 *
 * <p><b>2026-11-23</b>：实现 {@link Serializable}。
 * 该对象会被 {@code SchemaStatService#getOverview()} 放进概览 Map，
 * 而概览结果在内网环境会随会话/缓存一起被序列化，
 * 未实现序列化接口时报
 * {@code NotSerializableException: avicit.form.datagovernance.entity.RelationCoverage}。
 * 类中只有两个 Long 字段，序列化无副作用。</p>
 *
 * @author datagovernance Team
 */
public class RelationCoverage implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long configuredCount;
    private Long estimatedTotal;

    public Long getConfiguredCount() { return configuredCount; }
    public void setConfiguredCount(Long configuredCount) { this.configuredCount = configuredCount; }

    public Long getEstimatedTotal() { return estimatedTotal; }
    public void setEstimatedTotal(Long estimatedTotal) { this.estimatedTotal = estimatedTotal; }
}
