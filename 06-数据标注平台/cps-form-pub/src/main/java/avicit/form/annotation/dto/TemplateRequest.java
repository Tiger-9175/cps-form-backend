package avicit.form.annotation.dto;

/** 模板新增/编辑请求。 */
public class TemplateRequest {

    private String templateCode;
    private String templateName;
    private String dataType;
    private String taskType;
    private String description;
    private String schemaJson;
    private String version;
    private String remark;

    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getDataType() { return dataType; }
    public void setDataType(String dataType) { this.dataType = dataType; }

    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSchemaJson() { return schemaJson; }
    public void setSchemaJson(String schemaJson) { this.schemaJson = schemaJson; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
