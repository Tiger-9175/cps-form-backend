package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 画像指标新增 - 请求 DTO
 *
 * <p>字段与前端 ProfileMetricView 表单一一对应，由 Service 转换为实体后入库。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class ProfileMetricCreateRequest {

    /** 指标编码，必填 */
    @NotBlank
    private String metricCode;
    /** 指标名称，必填 */
    @NotBlank
    private String metricName;
    /** 指标类型，必填 */
    @NotBlank
    private String metricType;
    /** 适用数据类型（逗号分隔，如 NUMBER,VARCHAR），可选 */
    private String applyDataType;
    /** SQL 模板，可选 */
    private String sqlTemplate;
    /** 结果类型：数值/百分比/字符串/布尔值，可选 */
    private String resultType;
    /** 描述说明，可选 */
    private String description;
    /** 排序序号，可选 */
    private Integer sortOrder;
    /** 启用状态：1-启用，0-禁用，可选 */
    private Integer status;

    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public String getMetricType() { return metricType; }
    public void setMetricType(String metricType) { this.metricType = metricType; }

    public String getApplyDataType() { return applyDataType; }
    public void setApplyDataType(String applyDataType) { this.applyDataType = applyDataType; }

    public String getSqlTemplate() { return sqlTemplate; }
    public void setSqlTemplate(String sqlTemplate) { this.sqlTemplate = sqlTemplate; }

    public String getResultType() { return resultType; }
    public void setResultType(String resultType) { this.resultType = resultType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
