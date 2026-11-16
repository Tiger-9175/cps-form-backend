package avicit.form.datagovernance.entity;

import java.time.LocalDateTime;

/**
 * 调用记录实体
 * 用于追踪 API 调用量和配额使用情况
 *
 * @author datagovernance Team
 * @since V3.8.0
 */
public class UsageRecord {

    /** 主键，自增 */
    private Long id;
    /** 调用用户 */
    private String userName;
    /** API 端点路径 */
    private String endpoint;
    /** 调用时间 */
    private LocalDateTime callTime;
    /** 响应时间（毫秒） */
    private Long responseTime;
    /** 调用是否成功 */
    private Boolean success;
    /** 调用者 IP */
    private String clientIp;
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

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public LocalDateTime getCallTime() {
        return callTime;
    }

    public void setCallTime(LocalDateTime callTime) {
        this.callTime = callTime;
    }

    public Long getResponseTime() {
        return responseTime;
    }

    public void setResponseTime(Long responseTime) {
        this.responseTime = responseTime;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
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
