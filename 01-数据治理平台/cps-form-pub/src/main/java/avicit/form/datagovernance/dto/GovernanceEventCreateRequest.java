package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;

/**
 * 治理事件创建请求 DTO
 *
 * <p>用于 POST /api/form/governance-calendar/events 端点的请求体。</p>
 *
 * <p>当前 Service 层 createEvent 方法仍接收 Map，Controller 内将本 DTO 转为 Map 透传。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class GovernanceEventCreateRequest {

    /** 事件类型，必填 */
    @NotBlank
    private String eventType;
    /** 事件标题，必填 */
    @NotBlank
    private String title;
    /** 事件日期（YYYY-MM-DD），必填 */
    @NotBlank
    private String eventDate;
    /** 事件描述，可选 */
    private String description;
    /** 所属组织编码，可选 */
    private String orgCode;
    /** 关联对象 ID，可选 */
    private Long relatedObjectId;
    /** 提醒天数，可选 */
    private Integer reminderDays;

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getEventDate() { return eventDate; }
    public void setEventDate(String eventDate) { this.eventDate = eventDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getOrgCode() { return orgCode; }
    public void setOrgCode(String orgCode) { this.orgCode = orgCode; }

    public Long getRelatedObjectId() { return relatedObjectId; }
    public void setRelatedObjectId(Long relatedObjectId) { this.relatedObjectId = relatedObjectId; }

    public Integer getReminderDays() { return reminderDays; }
    public void setReminderDays(Integer reminderDays) { this.reminderDays = reminderDays; }
}
