package avicit.form.datagovernance.entity;

/**
 * 列业务元数据实体 (COLUMN_BUSINESS_META)
 *
 * <p>V5.0 改造：迁移到 GB/T 43697 安全分类分级标准</p>
 * <ul>
 *   <li>移除 V3.3.0 计划但未落地的 classificationCategoryId 字段（DDL 中从未存在该列）</li>
 *   <li>sensitiveLevel 标注为 @Deprecated，后续版本将删除，请使用 securityLevel</li>
 *   <li>新增 securityCategory / securityLevel，与 TableBusinessMeta 保持一致</li>
 * </ul>
 *
 * @author datagovernance Team
 */
public class ColumnBusinessMeta {

    private String columnName;
    private String tableName;
    private String businessName;
    private String businessDesc;
    /** @deprecated V5.0起请使用 securityLevel（GB/T 43697）。sensitiveLevel 存中文（公开/内部/敏感/机密），后续版本将删除 */
    @Deprecated
    private String sensitiveLevel;
    private String dataDomain;
    /** 安全分类（GB/T 43697：PERSONAL_INFO/ORG_BUSINESS/PUBLIC_DATA/LEGAL_CONTROL） */
    private String securityCategory;
    /** 安全级别（在对应安全分类下的级别，如 L1-一般 / L2-敏感 / L3-重要） */
    private String securityLevel;

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessDesc() { return businessDesc; }
    public void setBusinessDesc(String businessDesc) { this.businessDesc = businessDesc; }

    public String getSensitiveLevel() { return sensitiveLevel; }
    public void setSensitiveLevel(String sensitiveLevel) { this.sensitiveLevel = sensitiveLevel; }

    public String getDataDomain() { return dataDomain; }
    public void setDataDomain(String dataDomain) { this.dataDomain = dataDomain; }

    public String getSecurityCategory() { return securityCategory; }
    public void setSecurityCategory(String securityCategory) { this.securityCategory = securityCategory; }

    public String getSecurityLevel() { return securityLevel; }
    public void setSecurityLevel(String securityLevel) { this.securityLevel = securityLevel; }
}
