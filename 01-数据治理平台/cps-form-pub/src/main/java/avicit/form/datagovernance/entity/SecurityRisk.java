package avicit.form.datagovernance.entity;

import java.util.Date;

/**
 * 安全风险实体
 * 记录数据安全风险项，包含风险等级、来源、检测时间、解决状态等字段
 *
 * @author datagovernance Team
 * @since 2026-07-25
 */
public class SecurityRisk {

    private Long id;
    private String title;
    private String description;
    private String riskType;
    private String riskLevel;
    private String tableName;
    private String columnName;
    private String source;
    private String suggestion;
    private String status;
    private String handler;
    private Date detectedAt;
    private Boolean resolved;
    private Date resolvedAt;

    // ==================== Getters & Setters ====================

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getRiskType() { return riskType; }
    public void setRiskType(String riskType) { this.riskType = riskType; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getHandler() { return handler; }
    public void setHandler(String handler) { this.handler = handler; }

    public Date getDetectedAt() { return detectedAt; }
    public void setDetectedAt(Date detectedAt) { this.detectedAt = detectedAt; }

    public Boolean getResolved() { return resolved; }
    public void setResolved(Boolean resolved) { this.resolved = resolved; }

    public Date getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Date resolvedAt) { this.resolvedAt = resolvedAt; }
}
