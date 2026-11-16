package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据订阅实体 (DATA_SUBSCRIPTION)
 *
 * <p>继承 {@link BaseEntity}，复用主键 id 与审计字段（createTime/updateTime），
 * 本类仅保留业务字段。</p>
 *
 * @author datagovernance Team
 */
public class DataSubscription extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 订阅人 */
    private String subscriber;
    /** 订阅的表名 */
    private String tableName;
    /** 订阅类型（TABLE_CHANGE/SCHEMA_CHANGE/DATA_QUALITY） */
    private String subType;
    /** 订阅状态（ACTIVE/INACTIVE） */
    private String status;
    /** 通知渠道（EMAIL/SMS/IM） */
    private String notifyChannel;

    public String getSubscriber() { return subscriber; }
    public void setSubscriber(String subscriber) { this.subscriber = subscriber; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getSubType() { return subType; }
    public void setSubType(String subType) { this.subType = subType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotifyChannel() { return notifyChannel; }
    public void setNotifyChannel(String notifyChannel) { this.notifyChannel = notifyChannel; }
}
