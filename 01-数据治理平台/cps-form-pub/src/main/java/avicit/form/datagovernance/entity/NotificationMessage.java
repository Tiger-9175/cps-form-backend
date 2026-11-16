package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 通知消息实体 (NOTIFICATION_MESSAGE)
 *
 * <p>继承 {@link BaseEntity}，复用主键 id 与审计字段（createTime），
 * 本类仅保留业务字段。</p>
 *
 * @author datagovernance Team
 */
public class NotificationMessage extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 接收人 */
    private String recipient;
    /** 消息标题 */
    private String title;
    /** 消息内容 */
    private String content;
    /** 消息类型（ALERT/NOTICE/APPROVAL） */
    private String msgType;
    /** 是否已读（0-未读，1-已读） */
    private Integer isRead;

    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getMsgType() { return msgType; }
    public void setMsgType(String msgType) { this.msgType = msgType; }

    public Integer getIsRead() { return isRead; }
    public void setIsRead(Integer isRead) { this.isRead = isRead; }
}
