package avicit.form.datagovernance.entity;

/**
 * 剖析指标定义实体 (PROFILE_METRIC_DEF)
 *
 * @author datagovernance Team
 */
public class ProfileMetricDef {

    private Long id;
    private String metricCode;
    private String metricName;
    private String metricType;
    private String metricDesc;
    private String sqlTemplate;
    private String applyDataType;
    private String resultType;
    private Integer enabled;
    private Integer sortOrder;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public String getMetricType() { return metricType; }
    public void setMetricType(String metricType) { this.metricType = metricType; }

    public String getMetricDesc() { return metricDesc; }
    public void setMetricDesc(String metricDesc) { this.metricDesc = metricDesc; }

    public String getSqlTemplate() { return sqlTemplate; }
    public void setSqlTemplate(String sqlTemplate) { this.sqlTemplate = sqlTemplate; }

    public String getApplyDataType() { return applyDataType; }
    public void setApplyDataType(String applyDataType) { this.applyDataType = applyDataType; }

    public String getResultType() { return resultType; }
    public void setResultType(String resultType) { this.resultType = resultType; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
