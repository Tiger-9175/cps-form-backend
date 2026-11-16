package avicit.form.datagovernance.entity;

import java.time.LocalDateTime;

/**
 * 变更通知实体
 * 存储表结构变更、数据质量变更等通知消息
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
public class ChangeNotification {

    /** 主键，自增 */
    private Long id;
    /** 通知标题 */
    private String title;
    /** 通知内容 */
    private String content;
    /** 变更类型：STRUCTURE_CHANGE / DATA_CHANGE / QUALITY_ALERT */
    private String changeType;
    /** 影响的表名 */
    private String tableName;
    /** 收件人用户名 */
    private String userName;
    /** 是否已读：0-未读 1-已读 */
    private Integer isRead;
    /** 创建时间 */
    private LocalDateTime createdAt;
    /** 更新时间 */
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Integer getIsRead() {
        return isRead;
    }

    public void setIsRead(Integer isRead) {
        this.isRead = isRead;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
