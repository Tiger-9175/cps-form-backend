package avicit.form.datagovernance.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * API Key 实体 (API_KEY)
 * 含 LEFT JOIN 关联的 API 名称、路径、描述
 *
 * @author datagovernance Team
 */
public class ApiKey {

    private Long id;
    private Long apiId;
    private String keyValue;
    private String applicant;
    private String applicantId;
    private String status;
    private String applyReason;
    private Integer rateLimit;
    private Long callCount;
    private String createTime;
    private String expireTime;
    private String updateTime;
    private String lastUsedTime;
    /** LEFT JOIN DG_DATA_API_CONFIG 获得 */
    private String apiName;
    /** LEFT JOIN DG_DATA_API_CONFIG 获得 */
    private String apiPath;
    /** LEFT JOIN DG_DATA_API_CONFIG 获得 */
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getApiId() { return apiId; }
    public void setApiId(Long apiId) { this.apiId = apiId; }

    /** API Key 值（序列化时自动脱敏，仅在创建/刷新时通过 Map 返回完整值） */
    @JsonIgnore
    public String getKeyValue() { return keyValue; }
    public void setKeyValue(String keyValue) { this.keyValue = keyValue; }

    /**
     * 返回脱敏后的 Key 显示值（列表页展示用）。
     * 格式：前15字符 + "..." + 后8字符，如 "sk-abc123def456...89abcdef"
     */
    public String getMaskedKey() {
        if (keyValue == null || keyValue.isEmpty()) {
            return "";
        }
        if (keyValue.length() <= 23) {
            // Key 太短，返回前一半 + "..."
            int half = Math.max(keyValue.length() / 2, 8);
            return keyValue.substring(0, half) + "...";
        }
        return keyValue.substring(0, 15) + "..." + keyValue.substring(keyValue.length() - 8);
    }

    public String getApplicant() { return applicant; }
    public void setApplicant(String applicant) { this.applicant = applicant; }

    public String getApplicantId() { return applicantId; }
    public void setApplicantId(String applicantId) { this.applicantId = applicantId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getApplyReason() { return applyReason; }
    public void setApplyReason(String applyReason) { this.applyReason = applyReason; }

    public Integer getRateLimit() { return rateLimit; }
    public void setRateLimit(Integer rateLimit) { this.rateLimit = rateLimit; }

    public Long getCallCount() { return callCount; }
    public void setCallCount(Long callCount) { this.callCount = callCount; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getExpireTime() { return expireTime; }
    public void setExpireTime(String expireTime) { this.expireTime = expireTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getLastUsedTime() { return lastUsedTime; }
    public void setLastUsedTime(String lastUsedTime) { this.lastUsedTime = lastUsedTime; }

    public String getApiName() { return apiName; }
    public void setApiName(String apiName) { this.apiName = apiName; }

    public String getApiPath() { return apiPath; }
    public void setApiPath(String apiPath) { this.apiPath = apiPath; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
