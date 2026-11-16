package avicit.form.datagovernance.entity;

/**
 * 质量问题忽略规则实体 (QUALITY_IGNORE_RULE)
 *
 * @author datagovernance Team
 */
public class QCIgnoreRule {

    private Long id;
    private String tableName;
    private String issueType;
    private String columnName;
    private String reason;
    private String createTime;
    private String creator;
    /** 忽略原因（findAllIgnoreRules 查询用别名，对应 IGNORE_REASON 列） */
    private String ignoreReason;
    /** 创建人（findAllIgnoreRules 查询用别名，对应 CREATE_BY 列） */
    private String createBy;
    /** 是否生效：1启用(默认) / 0停用；停用后不参与检查抑制（P1-8 新增） */
    private Integer enabled;
    /** 最后修改人（P1-8 新增） */
    private String updateBy;
    /** 最后修改时间（P1-8 新增） */
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getCreator() { return creator; }
    public void setCreator(String creator) { this.creator = creator; }

    public String getIgnoreReason() { return ignoreReason; }
    public void setIgnoreReason(String ignoreReason) { this.ignoreReason = ignoreReason; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
}
