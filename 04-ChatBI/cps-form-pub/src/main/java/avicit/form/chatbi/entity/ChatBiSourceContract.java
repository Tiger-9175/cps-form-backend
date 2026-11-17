package avicit.form.chatbi.entity;

/** 数据源契约：API 指标或 SQL 模板的可执行能力声明。 */
public class ChatBiSourceContract {

    private Long id;
    private String sourceType;
    private String sourceRef;
    private String sourceName;
    private String endpoint;
    private String datasource;
    private String templateSql;
    private String paramSchema;
    private String responseSchema;
    private String dimensionsJson;
    private String timeField;
    private String grain;
    private String freshness;
    private Integer maxRows;
    private Integer timeoutMs;
    private String owner;
    private String version;
    private String status;
    private String validateMessage;
    private String createdBy;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getSourceRef() { return sourceRef; }
    public void setSourceRef(String sourceRef) { this.sourceRef = sourceRef; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getDatasource() { return datasource; }
    public void setDatasource(String datasource) { this.datasource = datasource; }

    public String getTemplateSql() { return templateSql; }
    public void setTemplateSql(String templateSql) { this.templateSql = templateSql; }

    public String getParamSchema() { return paramSchema; }
    public void setParamSchema(String paramSchema) { this.paramSchema = paramSchema; }

    public String getResponseSchema() { return responseSchema; }
    public void setResponseSchema(String responseSchema) { this.responseSchema = responseSchema; }

    public String getDimensionsJson() { return dimensionsJson; }
    public void setDimensionsJson(String dimensionsJson) { this.dimensionsJson = dimensionsJson; }

    public String getTimeField() { return timeField; }
    public void setTimeField(String timeField) { this.timeField = timeField; }

    public String getGrain() { return grain; }
    public void setGrain(String grain) { this.grain = grain; }

    public String getFreshness() { return freshness; }
    public void setFreshness(String freshness) { this.freshness = freshness; }

    public Integer getMaxRows() { return maxRows; }
    public void setMaxRows(Integer maxRows) { this.maxRows = maxRows; }

    public Integer getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(Integer timeoutMs) { this.timeoutMs = timeoutMs; }

    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getValidateMessage() { return validateMessage; }
    public void setValidateMessage(String validateMessage) { this.validateMessage = validateMessage; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
