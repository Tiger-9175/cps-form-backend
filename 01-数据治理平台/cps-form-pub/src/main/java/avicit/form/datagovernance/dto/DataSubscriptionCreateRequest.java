package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 数据订阅 - 新增请求 DTO
 *
 * <p>不含 id/createTime/updateTime 等审计字段（由系统自动填充）。</p>
 *
 * <p>用于 POST /api/form/subscription 端点。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataSubscriptionCreateRequest {

    /** 表名 */
    @NotNull
    private String tableName;

    /** 中文名 */
    private String tableCnName;

    /** 订阅类型:TABLE_CHANGE/SCHEMA_CHANGE/DATA_QUALITY */
    @NotNull
    private String subscribeType;

    /** 通知渠道:EMAIL/SMS/IM */
    private String notifyChannel;

    /** 状态:ACTIVE/PAUSED */
    private String status;

    /** 订阅时间 */
    private String subscribeTime;

    /** 订阅人 */
    private String subscriber;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTableCnName() { return tableCnName; }
    public void setTableCnName(String tableCnName) { this.tableCnName = tableCnName; }

    public String getSubscribeType() { return subscribeType; }
    public void setSubscribeType(String subscribeType) { this.subscribeType = subscribeType; }

    public String getNotifyChannel() { return notifyChannel; }
    public void setNotifyChannel(String notifyChannel) { this.notifyChannel = notifyChannel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSubscribeTime() { return subscribeTime; }
    public void setSubscribeTime(String subscribeTime) { this.subscribeTime = subscribeTime; }

    public String getSubscriber() { return subscriber; }
    public void setSubscriber(String subscriber) { this.subscriber = subscriber; }

}