package avicit.form.datagovernance.dto;

/**
 * 通知消息 - 新增请求 DTO
 *
 * <p>不含 id/createTime/updateTime 等审计字段（由系统自动填充）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class NotificationMessageCreateRequest {

    /** 类型:CHANGE/QUALITY_ALERT/PERMISSION/API */
    private String type;

    /** 标题 */
    private String title;

    /** 内容 */
    private String content;

    /** 已读:0/1 */
    private Integer readStatus;

    /** 接收人 */
    private String recipient;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public Integer getReadStatus() { return readStatus; }
    public void setReadStatus(Integer readStatus) { this.readStatus = readStatus; }

    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }

}