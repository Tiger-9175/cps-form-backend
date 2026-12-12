package avicit.form.annotation.dto;

import java.util.List;

/** 反馈转补标任务请求。 */
public class FeedbackToTaskRequest {

    private Long templateId;
    private List<Long> itemIds;
    private Boolean autoPublish;
    private String assigneeId;
    private String assigneeName;

    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }

    public List<Long> getItemIds() { return itemIds; }
    public void setItemIds(List<Long> itemIds) { this.itemIds = itemIds; }

    public Boolean getAutoPublish() { return autoPublish; }
    public void setAutoPublish(Boolean autoPublish) { this.autoPublish = autoPublish; }

    public String getAssigneeId() { return assigneeId; }
    public void setAssigneeId(String assigneeId) { this.assigneeId = assigneeId; }

    public String getAssigneeName() { return assigneeName; }
    public void setAssigneeName(String assigneeName) { this.assigneeName = assigneeName; }
}
