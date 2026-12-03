package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 分发配置 (MDM_DISTRIBUTION_CONFIG)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmDistributionConfig {

    private Long id;
    private Long domainId;
    private String configName;
    private String targetSystem;
    private String targetUrl;
    private String method;
    private String headers;
    private String enabled;
    private String createTime;
    private String updateTime;

    // ===== 2026-11-23 补齐：表有列但实体缺失的映射 =====
    /** 目标名称 */
    private String targetName;
    /** 目标类型：REST / DB / FILE / KAFKA */
    private String targetType;
    /** HTTP 请求头（JSON） */
    private String headersJson;
    /** 认证方式：NONE / BASIC / TOKEN / API_KEY */
    private String authType;
    /** 认证配置（JSON 或密文） */
    private String authConfig;
    /** 文件格式：CSV / JSON / EXCEL */
    private String fileFormat;
    /** 文件输出路径 */
    private String filePath;
    /** 是否自动同步：1 是 / 0 否 */
    private Integer autoSync;
    /** 单批推送条数 */
    private Integer batchSize;
    /** 失败重试次数 */
    private Integer retryTimes;
    /** 外发字段映射（JSON） */
    private String fieldMapping;
    /** 定时表达式（自动同步时使用） */
    private String cronExpression;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;


    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getConfigName() { return configName; }
    public void setConfigName(String configName) { this.configName = configName; }

    public String getTargetSystem() { return targetSystem; }
    public void setTargetSystem(String targetSystem) { this.targetSystem = targetSystem; }

    public String getTargetUrl() { return targetUrl; }
    public void setTargetUrl(String targetUrl) { this.targetUrl = targetUrl; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getHeaders() { return headers; }
    public void setHeaders(String headers) { this.headers = headers; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "MdmDistributionConfig{" +
                "id=" + id +
                ", domainId=" + domainId +
                ", configName='" + configName + '\'' +
                ", targetSystem='" + targetSystem + '\'' +
                ", targetUrl='" + targetUrl + '\'' +
                ", method='" + method + '\'' +
                ", headers='" + headers + '\'' +
                ", enabled='" + enabled + '\'' +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                '}';
    }

    public String getTargetName() { return targetName; }
    public void setTargetName(String targetName) { this.targetName = targetName; }

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }

    public String getHeadersJson() { return headersJson; }
    public void setHeadersJson(String headersJson) { this.headersJson = headersJson; }

    public String getAuthType() { return authType; }
    public void setAuthType(String authType) { this.authType = authType; }

    public String getAuthConfig() { return authConfig; }
    public void setAuthConfig(String authConfig) { this.authConfig = authConfig; }

    public String getFileFormat() { return fileFormat; }
    public void setFileFormat(String fileFormat) { this.fileFormat = fileFormat; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Integer getAutoSync() { return autoSync; }
    public void setAutoSync(Integer autoSync) { this.autoSync = autoSync; }

    public Integer getBatchSize() { return batchSize; }
    public void setBatchSize(Integer batchSize) { this.batchSize = batchSize; }

    public Integer getRetryTimes() { return retryTimes; }
    public void setRetryTimes(Integer retryTimes) { this.retryTimes = retryTimes; }

    public String getFieldMapping() { return fieldMapping; }
    public void setFieldMapping(String fieldMapping) { this.fieldMapping = fieldMapping; }

    public String getCronExpression() { return cronExpression; }
    public void setCronExpression(String cronExpression) { this.cronExpression = cronExpression; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
}
