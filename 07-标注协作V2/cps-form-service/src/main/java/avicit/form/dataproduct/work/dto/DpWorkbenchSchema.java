package avicit.form.dataproduct.work.dto;

import avicit.form.dataproduct.spec.domain.DpLabel;

import java.util.List;

/** 标注工作台上下文：工作项 + 任务 + 模板 + 标签 + 规范。 */
public class DpWorkbenchSchema {

    private Long workItemId;
    private Integer annotatorSlot;
    private String status;
    private String draftJson;
    private Long taskId;
    private String taskName;
    private String dataType;
    private String taskType;
    private Long templateId;
    private String schemaJson;
    private String guidelineTitle;
    private String guidelineContent;
    private List<DpLabel> labels;

    public Long getWorkItemId() {
        return workItemId;
    }

    public void setWorkItemId(Long workItemId) {
        this.workItemId = workItemId;
    }

    public Integer getAnnotatorSlot() {
        return annotatorSlot;
    }

    public void setAnnotatorSlot(Integer annotatorSlot) {
        this.annotatorSlot = annotatorSlot;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDraftJson() {
        return draftJson;
    }

    public void setDraftJson(String draftJson) {
        this.draftJson = draftJson;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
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

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getSchemaJson() {
        return schemaJson;
    }

    public void setSchemaJson(String schemaJson) {
        this.schemaJson = schemaJson;
    }

    public String getGuidelineTitle() {
        return guidelineTitle;
    }

    public void setGuidelineTitle(String guidelineTitle) {
        this.guidelineTitle = guidelineTitle;
    }

    public String getGuidelineContent() {
        return guidelineContent;
    }

    public void setGuidelineContent(String guidelineContent) {
        this.guidelineContent = guidelineContent;
    }

    public List<DpLabel> getLabels() {
        return labels;
    }

    public void setLabels(List<DpLabel> labels) {
        this.labels = labels;
    }
}
