package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 合规项映射实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class ComplianceItemMapping extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 合规要求ID */
    private Long requirementId;
    /** 映射项类型 */
    private String itemType;
    /** 映射项ID */
    private Long itemId;
    /** 覆盖状态 */
    private String coverageStatus;
    /** 差距描述 */
    private String gapDescription;
    /** 整改计划 */
    private String remediationPlan;

    public Long getRequirementId() { return requirementId; }
    public void setRequirementId(Long requirementId) { this.requirementId = requirementId; }

    public String getItemType() { return itemType; }
    public void setItemType(String itemType) { this.itemType = itemType; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getCoverageStatus() { return coverageStatus; }
    public void setCoverageStatus(String coverageStatus) { this.coverageStatus = coverageStatus; }

    public String getGapDescription() { return gapDescription; }
    public void setGapDescription(String gapDescription) { this.gapDescription = gapDescription; }

    public String getRemediationPlan() { return remediationPlan; }
    public void setRemediationPlan(String remediationPlan) { this.remediationPlan = remediationPlan; }
}
