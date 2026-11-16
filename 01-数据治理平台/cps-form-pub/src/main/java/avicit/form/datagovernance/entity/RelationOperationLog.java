package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 关系操作日志实体 (RELATION_OPERATION_LOG)
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class RelationOperationLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关系ID */
    private Long relationId;

    /** 操作:discover/approve/reject/ignore/add/edit/delete */
    private String action;

    /** 操作人 */
    private String operator;

    /** 操作时间 */
    private String operateTime;

    /** 备注 */
    private String remark;

    /** 详情 */
    private String detail;

    public Long getRelationId() { return relationId; }
    public void setRelationId(Long relationId) { this.relationId = relationId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }

    public String getOperateTime() { return operateTime; }
    public void setOperateTime(String operateTime) { this.operateTime = operateTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

}