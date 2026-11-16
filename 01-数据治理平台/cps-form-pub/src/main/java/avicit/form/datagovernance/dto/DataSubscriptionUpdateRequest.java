package avicit.form.datagovernance.dto;

/**
 * 数据订阅 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataSubscriptionUpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 表名 */
    private String tableName;

    /** 中文名 */
    private String tableCnName;

    /** 订阅类型 */
    private String subscribeType;

    /** 状态:ACTIVE/PAUSED */
    private String status;

    /** 订阅时间 */
    private String subscribeTime;

    /** 订阅人 */
    private String subscriber;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTableCnName() { return tableCnName; }
    public void setTableCnName(String tableCnName) { this.tableCnName = tableCnName; }

    public String getSubscribeType() { return subscribeType; }
    public void setSubscribeType(String subscribeType) { this.subscribeType = subscribeType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSubscribeTime() { return subscribeTime; }
    public void setSubscribeTime(String subscribeTime) { this.subscribeTime = subscribeTime; }

    public String getSubscriber() { return subscriber; }
    public void setSubscriber(String subscriber) { this.subscriber = subscriber; }

}