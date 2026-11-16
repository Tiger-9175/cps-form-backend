package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultOperationLog —— 对应表 RESULT_OPERATION_LOG（列注释取自库内 COMMENT）
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 */
public class ResultOperationLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String operator;

    /** FIELD_CREATE/FIELD_DISABLE/RESULT_DELETE/ATTACH_UPLOAD ... */
    private String action;

    /** FIELD_DEF/RESULT/ATTACHMENT/CATEGORY */
    private String targetType;

    private Long targetId;

    private String targetName;

    /** 变更前快照（JSON） */
    private String beforeValue;

    /** 变更后快照（JSON） */
    private String afterValue;

    private String opTime;

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public String getBeforeValue() {
        return beforeValue;
    }

    public void setBeforeValue(String beforeValue) {
        this.beforeValue = beforeValue;
    }

    public String getAfterValue() {
        return afterValue;
    }

    public void setAfterValue(String afterValue) {
        this.afterValue = afterValue;
    }

    public String getOpTime() {
        return opTime;
    }

    public void setOpTime(String opTime) {
        this.opTime = opTime;
    }

}
