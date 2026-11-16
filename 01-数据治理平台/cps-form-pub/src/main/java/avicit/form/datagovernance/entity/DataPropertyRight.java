package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 数据产权实体
 *
 * @author datagovernance Team
 */
public class DataPropertyRight extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 数据对象类型 */
    private String dataObjectType;
    /** 数据对象ID */
    private Long dataObjectId;
    /** 数据对象名称 */
    private String dataObjectName;
    /** 权利类型 */
    private String rightType;
    /** 权利持有人 */
    private String rightHolder;
    /** 持有人部门 */
    private String holderDept;
    /** 开始日期 */
    private String startDate;
    /** 结束日期 */
    private String endDate;
    /** 期限类型 */
    private String termType;
    /** 范围描述 */
    private String scopeDesc;
    /** 许可证号 */
    private String licenseNo;
    /** 状态 */
    private String status;
    /** 审批人 */
    private String approveBy;
    /** 审批时间 */
    private String approveTime;
    /** 描述 */
    private String description;

    public String getDataObjectType() { return dataObjectType; }
    public void setDataObjectType(String dataObjectType) { this.dataObjectType = dataObjectType; }

    public Long getDataObjectId() { return dataObjectId; }
    public void setDataObjectId(Long dataObjectId) { this.dataObjectId = dataObjectId; }

    public String getDataObjectName() { return dataObjectName; }
    public void setDataObjectName(String dataObjectName) { this.dataObjectName = dataObjectName; }

    public String getRightType() { return rightType; }
    public void setRightType(String rightType) { this.rightType = rightType; }

    public String getRightHolder() { return rightHolder; }
    public void setRightHolder(String rightHolder) { this.rightHolder = rightHolder; }

    public String getHolderDept() { return holderDept; }
    public void setHolderDept(String holderDept) { this.holderDept = holderDept; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getTermType() { return termType; }
    public void setTermType(String termType) { this.termType = termType; }

    public String getScopeDesc() { return scopeDesc; }
    public void setScopeDesc(String scopeDesc) { this.scopeDesc = scopeDesc; }

    public String getLicenseNo() { return licenseNo; }
    public void setLicenseNo(String licenseNo) { this.licenseNo = licenseNo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getApproveBy() { return approveBy; }
    public void setApproveBy(String approveBy) { this.approveBy = approveBy; }

    public String getApproveTime() { return approveTime; }
    public void setApproveTime(String approveTime) { this.approveTime = approveTime; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
