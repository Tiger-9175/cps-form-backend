package avicit.form.datagovernance.dto;

/**
 * 表标签更新请求 DTO
 *
 * <p>用于打标接力链的回写通道：各模块（资产目录/安全管理/业务域管理/建模平台）
 * 更新各自负责的标签组后，通过此 DTO 调用统一的标签回写接口。</p>
 *
 * <p>三组标签正交独立：每个标签组可以单独更新，也可以一起更新。
 * 没有传入的标签组字段会保持原值不变。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class TableLabelUpdateRequest {

    // ====== 资产分类标签（GB/T 47949）======
    /** 资产分类编码 */
    private String assetCategoryCode;
    /** 资产分类名称 */
    private String assetCategoryName;

    // ====== 安全分类分级标签（GB/T 43697）======
    /** 安全分类：PERSONAL_INFO/ORG_BUSINESS/PUBLIC_DATA/LEGAL_CONTROL */
    private String securityCategory;
    /** 安全级别：在对应安全分类下的级别 */
    private String securityLevel;

    // ====== 业务归属标签 ======
    /** 业务域叶子节点 ID（数据实体或流程） */
    private Long domainId;
    /** 业务归属完整路径，如：生产制造域/MES制造执行/工单主题 */
    private String domainPath;

    // ====== 数仓分层 ======
    /** 数仓分层：ODS/DWD/DWS/ADS */
    private String layerType;

    public String getAssetCategoryCode() { return assetCategoryCode; }
    public void setAssetCategoryCode(String assetCategoryCode) { this.assetCategoryCode = assetCategoryCode; }

    public String getAssetCategoryName() { return assetCategoryName; }
    public void setAssetCategoryName(String assetCategoryName) { this.assetCategoryName = assetCategoryName; }

    public String getSecurityCategory() { return securityCategory; }
    public void setSecurityCategory(String securityCategory) { this.securityCategory = securityCategory; }

    public String getSecurityLevel() { return securityLevel; }
    public void setSecurityLevel(String securityLevel) { this.securityLevel = securityLevel; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getDomainPath() { return domainPath; }
    public void setDomainPath(String domainPath) { this.domainPath = domainPath; }

    public String getLayerType() { return layerType; }
    public void setLayerType(String layerType) { this.layerType = layerType; }
}
