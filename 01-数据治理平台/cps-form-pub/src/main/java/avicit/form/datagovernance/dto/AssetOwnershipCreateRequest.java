package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 资产权属登记请求 DTO
 *
 * <p>用于业务对象的三类权属（归属方/处理方/运营方）登记。
 * 必填：businessObjectId。其余权属角色字段按实际填写。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class AssetOwnershipCreateRequest {

    /** 关联业务对象ID（必填） */
    @NotNull(message = "业务对象ID不能为空")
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
