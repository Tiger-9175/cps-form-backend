package avicit.form.datagovernance.entity;

import java.util.List;

/**
 * 表业务元数据实体 (TABLE_BUSINESS_META)
 * 含 LEFT JOIN 业务域表获得的 domainName
 *
 * @author datagovernance Team
 */
public class TableBusinessMeta {

    private Long id;
    private String tableName;
    private String tableAlias;
    private Long domainId;
    private String description;
    private String ownerDept;
    private String ownerUser;
    /** @deprecated V5.0起请使用 securityLevel（GB/T 43697）。dataLevel 关联 ClassificationGrade.gradeCode（保密法5级），后续版本将删除 */
    @Deprecated
    private String dataLevel;
    private String createTime;
    private String updateTime;
    /** LEFT JOIN DG_BUSINESS_DOMAIN 获得 */
    private String domainName;
    /** V3.2.0 新增字段 */
    private String dataVolume;
    private String updateFrequency;
    private String businessTags;
    /** @deprecated V5.0起请使用 securityLevel（GB/T 43697）。sensitiveLevel 存中文（公开/内部/敏感/机密），后续版本将删除 */
    @Deprecated
    private String sensitiveLevel;
    private Long rowCount;
    private String lastAccessTime;
    private Long accessCount;
    /** @deprecated DDL 无 BUSINESS_NAME 列，业务名称请使用 tableAlias（对应 TABLE_ALIAS 列） */
    @Deprecated
    private String businessName;
    /** @deprecated DDL 无 BUSINESS_DESC 列，业务描述请使用 description（对应 DESCRIPTION 列） */
    @Deprecated
    private String businessDesc;

    // ====== V5.0 三套标签体系字段 ======
    /** 资产分类编码（GB/T 47949） */
    private String assetCategoryCode;
    /** 资产分类名称（GB/T 47949） */
    private String assetCategoryName;
    /** 安全分类（GB/T 43697：个人信息类/组织经营类/公共数据类/法定管控类） */
    private String securityCategory;
    /** 安全级别（在安全分类下的级别） */
    private String securityLevel;
    /** 业务归属完整路径（如：生产制造域/MES制造执行/工单主题） */
    private String domainPath;
    /** 数仓分层（ODS/DWD/DWS/ADS） */
    private String layerType;
    /** 资产等级（CORE/IMPORTANT/NORMAL，V5.7 新增；表级打标口径） */
    private String assetLevel;

    // ====== V5.7 权责划分字段（业务 / IT / 数据 三条责任线） ======
    // 说明：数据负责人沿用既有的 ownerUser（OWNER_USER 列），此处不再重复建列。
    /** 业务负责单位 */
    private String bizOwnerDept;
    /** 业务负责领导 */
    private String bizOwnerLeader;
    /** 业务责任人 */
    private String bizOwnerUser;
    /** IT负责单位（默认：流程与数字化部-数字化工程办） */
    private String itOwnerDept;
    /** IT负责领导 */
    private String itOwnerLeader;
    /** IT责任人 */
    private String itOwnerUser;
    /** 数据负责单位（默认：流程与数字化部-数据治理办） */
    private String dataOwnerDept;
    /** 数据负责领导 */
    private String dataOwnerLeader;

    // ====== 查询参数（非数据库字段，仅用于 MyBatis 参数传递） ======
    /**
     * 关联标签（非数据库字段）
     *
     * <p>标签挂在业务对象上：TABLE_NAME → DG_BUSINESS_OBJECT_TABLE → DG_ASSET_TAG_RELATION
     * → DG_ASSET_TAG，由 Service 在列表查询后批量富化，供打标页「业务/技术/安全标签」列展示。</p>
     */
    private List<AssetTag> tags;

    private String keyword;
    private Integer offset;
    private Integer limit;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTableAlias() { return tableAlias; }
    public void setTableAlias(String tableAlias) { this.tableAlias = tableAlias; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getOwnerDept() { return ownerDept; }
    public void setOwnerDept(String ownerDept) { this.ownerDept = ownerDept; }

    public String getOwnerUser() { return ownerUser; }
    public void setOwnerUser(String ownerUser) { this.ownerUser = ownerUser; }

    public String getDataLevel() { return dataLevel; }
    public void setDataLevel(String dataLevel) { this.dataLevel = dataLevel; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getDomainName() { return domainName; }
    public void setDomainName(String domainName) { this.domainName = domainName; }

    public String getDataVolume() { return dataVolume; }
    public void setDataVolume(String dataVolume) { this.dataVolume = dataVolume; }

    public String getUpdateFrequency() { return updateFrequency; }
    public void setUpdateFrequency(String updateFrequency) { this.updateFrequency = updateFrequency; }

    public String getBusinessTags() { return businessTags; }
    public void setBusinessTags(String businessTags) { this.businessTags = businessTags; }

    public String getSensitiveLevel() { return sensitiveLevel; }
    public void setSensitiveLevel(String sensitiveLevel) { this.sensitiveLevel = sensitiveLevel; }

    public Long getRowCount() { return rowCount; }
    public void setRowCount(Long rowCount) { this.rowCount = rowCount; }

    public String getLastAccessTime() { return lastAccessTime; }
    public void setLastAccessTime(String lastAccessTime) { this.lastAccessTime = lastAccessTime; }

    public Long getAccessCount() { return accessCount; }
    public void setAccessCount(Long accessCount) { this.accessCount = accessCount; }

    /** @deprecated DDL 无 BUSINESS_NAME 列，查询时不会被填充，请使用 getTableAlias() */
    @Deprecated
    public String getBusinessName() { return businessName; }
    @Deprecated
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    /** @deprecated DDL 无 BUSINESS_DESC 列，查询时不会被填充，请使用 getDescription() */
    @Deprecated
    public String getBusinessDesc() { return businessDesc; }
    @Deprecated
    public void setBusinessDesc(String businessDesc) { this.businessDesc = businessDesc; }

    // ====== V5.0 三套标签体系字段 getter/setter ======
    public String getAssetCategoryCode() { return assetCategoryCode; }
    public void setAssetCategoryCode(String assetCategoryCode) { this.assetCategoryCode = assetCategoryCode; }

    public String getAssetCategoryName() { return assetCategoryName; }
    public void setAssetCategoryName(String assetCategoryName) { this.assetCategoryName = assetCategoryName; }

    public String getSecurityCategory() { return securityCategory; }
    public void setSecurityCategory(String securityCategory) { this.securityCategory = securityCategory; }

    public String getSecurityLevel() { return securityLevel; }
    public void setSecurityLevel(String securityLevel) { this.securityLevel = securityLevel; }

    public String getDomainPath() { return domainPath; }
    public void setDomainPath(String domainPath) { this.domainPath = domainPath; }

    public String getLayerType() { return layerType; }
    public void setLayerType(String layerType) { this.layerType = layerType; }

    // ====== V5.7 权责划分字段 getter/setter ======
    public String getBizOwnerDept() { return bizOwnerDept; }
    public void setBizOwnerDept(String bizOwnerDept) { this.bizOwnerDept = bizOwnerDept; }

    public String getBizOwnerLeader() { return bizOwnerLeader; }
    public void setBizOwnerLeader(String bizOwnerLeader) { this.bizOwnerLeader = bizOwnerLeader; }

    public String getBizOwnerUser() { return bizOwnerUser; }
    public void setBizOwnerUser(String bizOwnerUser) { this.bizOwnerUser = bizOwnerUser; }

    public String getItOwnerDept() { return itOwnerDept; }
    public void setItOwnerDept(String itOwnerDept) { this.itOwnerDept = itOwnerDept; }

    public String getItOwnerLeader() { return itOwnerLeader; }
    public void setItOwnerLeader(String itOwnerLeader) { this.itOwnerLeader = itOwnerLeader; }

    public String getItOwnerUser() { return itOwnerUser; }
    public void setItOwnerUser(String itOwnerUser) { this.itOwnerUser = itOwnerUser; }

    public String getDataOwnerDept() { return dataOwnerDept; }
    public void setDataOwnerDept(String dataOwnerDept) { this.dataOwnerDept = dataOwnerDept; }

    public String getDataOwnerLeader() { return dataOwnerLeader; }
    public void setDataOwnerLeader(String dataOwnerLeader) { this.dataOwnerLeader = dataOwnerLeader; }

    public String getAssetLevel() { return assetLevel; }
    public void setAssetLevel(String assetLevel) { this.assetLevel = assetLevel; }

    public List<AssetTag> getTags() { return tags; }
    public void setTags(List<AssetTag> tags) { this.tags = tags; }

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public Integer getOffset() { return offset; }
    public void setOffset(Integer offset) { this.offset = offset; }

    public Integer getLimit() { return limit; }
    public void setLimit(Integer limit) { this.limit = limit; }
}
