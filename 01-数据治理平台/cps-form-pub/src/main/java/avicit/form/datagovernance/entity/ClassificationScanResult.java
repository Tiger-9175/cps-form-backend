package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 扫描结果实体 (CLASSIFICATION_SCAN_RESULT)
 *
 * <p>记录每次扫描中每条匹配到的表/列的分级分类建议。
 * 继承 {@link BaseEntity}，复用主键 id 与审计字段（createTime），
 * 本类仅保留业务字段。</p>
 *
 * <p><b>关联查询字段</b>：ruleName/gradeName/categoryName 来自 JOIN 查询，
 * 非本表字段。</p>
 *
 * @author datagovernance Team
 */
public class ClassificationScanResult extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 扫描任务 ID */
    private Long taskId;
    /** 规则 ID */
    private Long ruleId;
    /** 表名 */
    private String tableName;
    /** 列名 */
    private String columnName;
    /** 扫描范围类型 */
    private String scopeType;
    /** 匹配的分级编码 */
    private String matchedGrade;
    /** 匹配的分类 ID */
    private Long matchedCategoryId;
    /** 匹配原因 */
    private String matchReason;
    /** 确认状态（PENDING/CONFIRMED/REJECTED） */
    private String confirmStatus;
    /** 确认人 */
    private String confirmedBy;
    /** 确认时间 */
    private String confirmedTime;
    /** 确认的分级编码 */
    private String confirmedGrade;
    /** 确认的分类 ID */
    private Long confirmedCategoryId;

    /** 关联查询字段：规则名称 */
    private String ruleName;
    /** 关联查询字段：分级显示名称 */
    private String gradeName;
    /** 关联查询字段：分类名称 */
    private String categoryName;

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public String getMatchedGrade() { return matchedGrade; }
    public void setMatchedGrade(String matchedGrade) { this.matchedGrade = matchedGrade; }

    public Long getMatchedCategoryId() { return matchedCategoryId; }
    public void setMatchedCategoryId(Long matchedCategoryId) { this.matchedCategoryId = matchedCategoryId; }

    public String getMatchReason() { return matchReason; }
    public void setMatchReason(String matchReason) { this.matchReason = matchReason; }

    public String getConfirmStatus() { return confirmStatus; }
    public void setConfirmStatus(String confirmStatus) { this.confirmStatus = confirmStatus; }

    public String getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }

    public String getConfirmedTime() { return confirmedTime; }
    public void setConfirmedTime(String confirmedTime) { this.confirmedTime = confirmedTime; }

    public String getConfirmedGrade() { return confirmedGrade; }
    public void setConfirmedGrade(String confirmedGrade) { this.confirmedGrade = confirmedGrade; }

    public Long getConfirmedCategoryId() { return confirmedCategoryId; }
    public void setConfirmedCategoryId(Long confirmedCategoryId) { this.confirmedCategoryId = confirmedCategoryId; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getGradeName() { return gradeName; }
    public void setGradeName(String gradeName) { this.gradeName = gradeName; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
}
