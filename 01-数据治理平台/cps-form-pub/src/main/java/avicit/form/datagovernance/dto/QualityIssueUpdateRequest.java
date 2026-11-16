package avicit.form.datagovernance.dto;

/**
 * 质量问题 - 更新请求 DTO
 *
 * <p>包含 id 及所有业务字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class QualityIssueUpdateRequest {

    /** 主键 ID */
    private Long id;

    /** 问题类型:DUPLICATE_KEY/NULL_VALUE/DATA_RANGE/UNIQUE_VIOLATION/FORMAT_INCONSISTENCY/REFERENTIAL_INTEGRITY */
    private String issueType;

    /** 严重级别:HIGH/MEDIUM/LOW */
    private String severity;

    /** 表名 */
    private String tableName;

    /** 表空间 */
    private String tablespace;

    /** 字段名 */
    private String columnName;

    /** 描述 */
    private String description;

    /** 状态:OPEN/FIXED/IGNORED */
    private String status;

    /** 发现时间 */
    private String foundTime;

    /** 负责人 */
    private String assignee;

    /** 规则名 */
    private String ruleName;

    /** 修复建议 */
    private String suggestion;

    /** 修复时间 */
    private String fixTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getFoundTime() { return foundTime; }
    public void setFoundTime(String foundTime) { this.foundTime = foundTime; }

    public String getAssignee() { return assignee; }
    public void setAssignee(String assignee) { this.assignee = assignee; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }

    public String getFixTime() { return fixTime; }
    public void setFixTime(String fixTime) { this.fixTime = fixTime; }

}