package avicit.form.datagovernance.dto;

/**
 * 数据订阅 - 响应 DTO
 *
 * <p>包含所有字段（含 id/createTime/updateTime/createBy/updateBy）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class DataSubscriptionResponse {

    /** 主键 ID */
    private Long id;
    /** 创建时间 */
    private String createTime;
    /** 更新时间 */
    private String updateTime;
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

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

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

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