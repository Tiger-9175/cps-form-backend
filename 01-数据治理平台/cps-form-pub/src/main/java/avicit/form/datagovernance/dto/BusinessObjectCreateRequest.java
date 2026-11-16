package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 业务对象 - 新增请求 DTO
 *
 * <p>不含 id/createTime/updateTime 等审计字段（由系统自动填充）。
 * 必填字段：businessName（名称）、businessDomainId（业务域）、businessDefinition（业务定义）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class BusinessObjectCreateRequest {

    /** 业务对象名称（必填） */
    @NotBlank(message = "业务对象名称不能为空")
    private String businessName;

    /** 业务对象编码（可选，不填则系统生成） */
    private String businessCode;

    /** 所属业务域ID（必填） */
    @NotNull(message = "所属业务域不能为空")
    private Long businessDomainId;

    /** 业务定义（必填） */
    @NotBlank(message = "业务定义不能为空")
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
