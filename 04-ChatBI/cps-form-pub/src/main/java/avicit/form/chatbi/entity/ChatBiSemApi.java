package avicit.form.chatbi.entity;

/** 指标平台 API 目录。 */
public class ChatBiSemApi {

    private String apiName;
    private String description;
    private String endpoint;
    private String method;
    private String paramsDesc;
    private String resultDesc;
    private String createTime;
    private String updateTime;

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getParamsDesc() { return paramsDesc; }
    public void setParamsDesc(String paramsDesc) { this.paramsDesc = paramsDesc; }

    public String getResultDesc() { return resultDesc; }
    public void setResultDesc(String resultDesc) { this.resultDesc = resultDesc; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
