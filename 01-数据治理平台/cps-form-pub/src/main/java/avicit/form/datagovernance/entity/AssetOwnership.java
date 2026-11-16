package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 资产权属实体 (ASSET_OWNERSHIP)
 *
 * <p>记录业务对象的三类权属角色：归属方（HOLDING）、处理方（PROCESSING）、运营方（OPERATING），
 * 每类权属含部门ID/名称与用户ID/名称。继承 {@link BaseEntity}，自动获得审计字段。</p>
 *
 * <p><b>字段与数据库列映射</b>：</p>
 * <ul>
 *   <li>businessObjectId ↔ BUSINESS_OBJECT_ID 业务对象ID</li>
 *   <li>holdingDeptId/Name ↔ HOLDING_DEPT_ID/NAME 归属部门</li>
 *   <li>holdingUserId/Name ↔ HOLDING_USER_ID/NAME 归属用户</li>
 *   <li>processingDeptId/Name ↔ PROCESSING_DEPT_ID/NAME 处理部门</li>
 *   <li>processingUserId/Name ↔ PROCESSING_USER_ID/NAME 处理用户</li>
 *   <li>operatingDeptId/Name ↔ OPERATING_DEPT_ID/NAME 运营部门</li>
 *   <li>operatingUserId/Name ↔ OPERATING_USER_ID/NAME 运营用户</li>
 *   <li>ownershipStatus ↔ OWNERSHIP_STATUS 权属状态</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetOwnership extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联业务对象ID（关联 BUSINESS_OBJECT） */
    private Long businessObjectId;
    /** 归属部门ID */
    private Long holdingDeptId;
    /** 归属部门名称 */
    private String holdingDeptName;
    /** 归属用户ID */
    private Long holdingUserId;
    /** 归属用户名称 */
    private String holdingUserName;
    /** 处理部门ID */
    private Long processingDeptId;
    /** 处理部门名称 */
    private String processingDeptName;
    /** 处理用户ID */
    private Long processingUserId;
    /** 处理用户名称 */
    private String processingUserName;
    /** 运营部门ID */
    private Long operatingDeptId;
    /** 运营部门名称 */
    private String operatingDeptName;
    /** 运营用户ID */
    private Long operatingUserId;
    /** 运营用户名称 */
    private String operatingUserName;
    /** 权属状态：registered-已登记 / pending-待确认 / transferred-已移交 */
    private String ownershipStatus;
    /** 权属说明 */
    private String ownershipDesc;

    public Long getBusinessObjectId() { return businessObjectId; }
    public void setBusinessObjectId(Long businessObjectId) { this.businessObjectId = businessObjectId; }

    public Long getHoldingDeptId() { return holdingDeptId; }
    public void setHoldingDeptId(Long holdingDeptId) { this.holdingDeptId = holdingDeptId; }

    public String getHoldingDeptName() { return holdingDeptName; }
    public void setHoldingDeptName(String holdingDeptName) { this.holdingDeptName = holdingDeptName; }

    public Long getHoldingUserId() { return holdingUserId; }
    public void setHoldingUserId(Long holdingUserId) { this.holdingUserId = holdingUserId; }

    public String getHoldingUserName() { return holdingUserName; }
    public void setHoldingUserName(String holdingUserName) { this.holdingUserName = holdingUserName; }

    public Long getProcessingDeptId() { return processingDeptId; }
    public void setProcessingDeptId(Long processingDeptId) { this.processingDeptId = processingDeptId; }

    public String getProcessingDeptName() { return processingDeptName; }
    public void setProcessingDeptName(String processingDeptName) { this.processingDeptName = processingDeptName; }

    public Long getProcessingUserId() { return processingUserId; }
    public void setProcessingUserId(Long processingUserId) { this.processingUserId = processingUserId; }

    public String getProcessingUserName() { return processingUserName; }
    public void setProcessingUserName(String processingUserName) { this.processingUserName = processingUserName; }

    public Long getOperatingDeptId() { return operatingDeptId; }
    public void setOperatingDeptId(Long operatingDeptId) { this.operatingDeptId = operatingDeptId; }

    public String getOperatingDeptName() { return operatingDeptName; }
    public void setOperatingDeptName(String operatingDeptName) { this.operatingDeptName = operatingDeptName; }

    public Long getOperatingUserId() { return operatingUserId; }
    public void setOperatingUserId(Long operatingUserId) { this.operatingUserId = operatingUserId; }

    public String getOperatingUserName() { return operatingUserName; }
    public void setOperatingUserName(String operatingUserName) { this.operatingUserName = operatingUserName; }

    public String getOwnershipStatus() { return ownershipStatus; }
    public void setOwnershipStatus(String ownershipStatus) { this.ownershipStatus = ownershipStatus; }

    public String getOwnershipDesc() { return ownershipDesc; }
    public void setOwnershipDesc(String ownershipDesc) { this.ownershipDesc = ownershipDesc; }
}
