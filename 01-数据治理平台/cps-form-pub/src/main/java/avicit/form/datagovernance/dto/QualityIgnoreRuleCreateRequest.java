package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 质量问题忽略规则 - 新增请求 DTO
 *
 * <p>用于 POST /api/form/quality/ignore-rule 端点。</p>
 *
 * <p>字段与 {@link avicit.form.datagovernance.entity.QCIgnoreRule} 业务字段对齐；
 * 不含 id/createTime（由系统自动填充）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class QualityIgnoreRuleCreateRequest {

    /** 表名 */
    @NotNull
    private String tableName;
    /** 问题类型 */
    @NotNull
    private String issueType;
    /** 字段名（可选，表级忽略时为空） */
    private String columnName;
    /** 忽略原因 */
    private String reason;
    /** 创建人 */
    private String createBy;

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
}
