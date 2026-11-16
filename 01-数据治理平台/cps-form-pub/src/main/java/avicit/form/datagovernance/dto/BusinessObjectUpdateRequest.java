package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 业务对象 - 更新请求 DTO
 *
 * <p>包含 id 及所有可编辑业务字段。id 必填，其余字段按需更新。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObjectUpdateRequest {

    /** 主键 ID（必填） */
    @NotNull(message = "主键ID不能为空")
    private Long id;

    /** 业务对象名称 */
    private String businessName;

    /** 业务对象编码 */
    private String businessCode;

    /** 所属业务域ID */
    private Long businessDomainId;

    /** 业务定义 */
    private String businessDefinition;

    /** 适用场景 */
    private String applicableScenarios;

    /** 责任部门ID */
    private Long ownerDeptId;

    /** 责任人用户ID */
    private Long ownerUserId;

    /** 责任人姓名（冗余列，与 ownerUserId 一起提交，供列表直接展示） */
    private String ownerUserName;

    /** 数据管家用户ID */
    private Long stewardUserId;

    /** IT支持人员用户ID */
    private Long itSupportUserId;

    /** 资产分级：core-核心 / important-重要 / normal-普通 */
    private String assetLevel;

    /** 资产状态：draft-草稿 / published-已发布 / offline-已下线 */
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessCode() { return businessCode; }
    public void setBusinessCode(String businessCode) { this.businessCode = businessCode; }

    public Long getBusinessDomainId() { return businessDomainId; }
    public void setBusinessDomainId(Long businessDomainId) { this.businessDomainId = businessDomainId; }

    public String getBusinessDefinition() { return businessDefinition; }
    public void setBusinessDefinition(String businessDefinition) { this.businessDefinition = businessDefinition; }

    public String getApplicableScenarios() { return applicableScenarios; }
    public void setApplicableScenarios(String applicableScenarios) { this.applicableScenarios = applicableScenarios; }

    public Long getOwnerDeptId() { return ownerDeptId; }
    public void setOwnerDeptId(Long ownerDeptId) { this.ownerDeptId = ownerDeptId; }

    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }

    public String getOwnerUserName() { return ownerUserName; }
    public void setOwnerUserName(String ownerUserName) { this.ownerUserName = ownerUserName; }

    public Long getStewardUserId() { return stewardUserId; }
    public void setStewardUserId(Long stewardUserId) { this.stewardUserId = stewardUserId; }

    public Long getItSupportUserId() { return itSupportUserId; }
    public void setItSupportUserId(Long itSupportUserId) { this.itSupportUserId = itSupportUserId; }

    public String getAssetLevel() { return assetLevel; }
    public void setAssetLevel(String assetLevel) { this.assetLevel = assetLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
