package avicit.form.datagovernance.entity;

/**
 * 质量监控范围-受控库清单实体 (QUALITY_MONITOR_SCOPE)
 *
 * <p>用于集中维护纳入质量监控的库（schema）或数据源，替代原先散落在
 * 各 Mapper XML 中的硬编码 owner 约定（如 {@code OWNER LIKE 'CPS%'}），
 * 实现"一处维护、全局生效"：新增库只需在本清单登记一次，
 * 元数据工作台、质量检查、治理评分、血缘构建等模块同步生效。</p>
 *
 * @author datagovernance Team
 * @since 2026-09-11
 */
public class QualityMonitorScope {

    /** 主键 */
    private Long id;
    /** 范围类型：SCHEMA(同实例schema) / DATASOURCE(跨实例数据源) */
    private String scopeType;
    /** 范围名称：owner名 或 数据源名称 */
    private String scopeName;
    /** 跨实例时指向 DATA_SOURCE_CONFIG.ID */
    private Long sourceId;
    /** 最近一次发现的对象数 */
    private Integer tableCnt;
    /** 状态：DISCOVERED(待确认) / ENABLED(已纳管) / DISABLED(已排除) */
    private String status;
    /** 是否启用：1启用 0停用 */
    private Integer enabled;
    /** 发现时间 */
    private String discoveredAt;
    /** 确认人 */
    private String confirmedBy;
    /** 确认时间 */
    private String confirmedAt;
    /** 备注 */
    private String remark;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public String getScopeName() { return scopeName; }
    public void setScopeName(String scopeName) { this.scopeName = scopeName; }

    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }

    public Integer getTableCnt() { return tableCnt; }
    public void setTableCnt(Integer tableCnt) { this.tableCnt = tableCnt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getDiscoveredAt() { return discoveredAt; }
    public void setDiscoveredAt(String discoveredAt) { this.discoveredAt = discoveredAt; }

    public String getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }

    public String getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(String confirmedAt) { this.confirmedAt = confirmedAt; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
