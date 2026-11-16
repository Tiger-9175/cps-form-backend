package avicit.form.datagovernance.entity;

import java.util.Date;

/**
 * 安全审计日志实体
 * 记录数据访问审计轨迹，包含操作类型、用户、目标表、时间戳等关键字段
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
public class AuditLog {

    private Long id;
    private String operationType;
    private String userName;
    private String tableName;
    private String description;
    private Date createdAt;

    // ==================== Getters & Setters ====================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperationType() { return operationType; }
    public void setOperationType(String operationType) { this.operationType = operationType; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
}
