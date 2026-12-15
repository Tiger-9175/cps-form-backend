package avicit.form.dataproduct.spec.dto;

/** 模板创建/更新请求。 */
public class DpTemplateRequest {

    private String templateCode;
    private String templateName;
    private String dataType;
    private String taskType;
    private Long labelSetId;
    private String schemaJson;
    private String description;

    public String getTemplateCode() {
        return templateCode;
    }

    public void setTemplateCode(String templateCode) {
        this.templateCode = templateCode;
    }

    public String getTemplateName() {
        return templateName;
    }

    public void setTemplateName(String templateName) {
        this.templateName = templateName;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public Long getLabelSetId() {
        return labelSetId;
    }

    public void setLabelSetId(Long labelSetId) {
        this.labelSetId = labelSetId;
    }

    public String getSchemaJson() {
        return schemaJson;
    }

    public void setSchemaJson(String schemaJson) {
        this.schemaJson = schemaJson;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
