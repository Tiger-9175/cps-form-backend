package avicit.form.datagovernance.entity;

/**
 * 审计日志实体 (CLASSIFICATION_AUDIT_LOG)
 * 记录所有分级/分类变更的完整审计轨迹
 *
 * @author datagovernance Team
 */
public class ClassificationAuditLog {

    private Long id;
    private String operationType;
    private String targetType;
    private Long targetId;
    private String tableName;
    private String columnName;
    private String oldGrade;
    private String newGrade;
    private Long oldCategoryId;
    private Long newCategoryId;
    private String changeReason;
    private String operator;
    private String operatorIp;
    private String createTime;

    /** 关联查询字段 */
    private String oldGradeName;
    private String newGradeName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOperationType() { return operationType; }
    public void setOperationType(String operationType) { this.operationType = operationType; }

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }

    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getOldGrade() { return oldGrade; }
    public void setOldGrade(String oldGrade) { this.oldGrade = oldGrade; }

    public String getNewGrade() { return newGrade; }
    public void setNewGrade(String newGrade) { this.newGrade = newGrade; }

    public Long getOldCategoryId() { return oldCategoryId; }
    public void setOldCategoryId(Long oldCategoryId) { this.oldCategoryId = oldCategoryId; }

    public Long getNewCategoryId() { return newCategoryId; }
    public void setNewCategoryId(Long newCategoryId) { this.newCategoryId = newCategoryId; }

    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getOperatorIp() { return operatorIp; }
    public void setOperatorIp(String operatorIp) { this.operatorIp = operatorIp; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getOldGradeName() { return oldGradeName; }
    public void setOldGradeName(String oldGradeName) { this.oldGradeName = oldGradeName; }

    public String getNewGradeName() { return newGradeName; }
    public void setNewGradeName(String newGradeName) { this.newGradeName = newGradeName; }
}
