package avicit.form.datagovernance.entity;

import java.time.LocalDateTime;

/**
 * 治理日历事件实体
 * 记录数据治理相关的周期性或一次性事件
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
public class GovernanceEvent {

    /** 主键，自增 */
    private Long id;
    /** 事件标题 */
    private String title;
    /** 事件描述 */
    private String description;
    /** 事件类型：QUALITY_CHECK / DATA_AUDIT / BACKUP / CLEANUP / GOVERNANCE_REVIEW */
    private String eventType;
    /** 事件开始时间 */
    private LocalDateTime startTime;
    /** 事件结束时间 */
    private LocalDateTime endTime;
    /** 事件负责人 */
    private String owner;
    /** 事件状态：PENDING / IN_PROGRESS / COMPLETED / CANCELLED */
    private String status;
    /** 关联的表名（可选） */
    private String relatedTable;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRelatedTable() {
        return relatedTable;
    }

    public void setRelatedTable(String relatedTable) {
        this.relatedTable = relatedTable;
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
