package avicit.form.datagovernance.dto;

import javax.validation.constraints.NotNull;

/**
 * 表业务元数据 - 保存请求 DTO
 *
 * <p>用于 POST /api/form/table-meta/save、POST /api/form/table-meta、
 * PUT /api/form/table-meta/{id} 端点。</p>
 *
 * <p>字段与 {@link avicit.form.datagovernance.entity.TableBusinessMeta} 业务字段对齐；
 * 不含 createTime/updateTime/domainName（由系统自动填充或查询时 JOIN 获得）。</p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableBusinessMetaSaveRequest {

    /** 主键 ID（更新时由 path 提供） */
    private Long id;
    /** 表名 */
    @NotNull
    private String tableName;
    /** 表别名 */
    private String tableAlias;
    /** 所属业务域 ID */
    private Long domainId;
    /** 描述 */
    private String description;
    /** 责任部门 */
    private String ownerDept;
    /** 责任人 */
    private String ownerUser;
    /** 数据级别 */
    private String dataLevel;
    /** 数据量级 */
    private String dataVolume;
    /** 更新频率 */
    private String updateFrequency;
    /** 业务标签（JSON 数组） */
    private String businessTags;
    /** 敏感级别 */
    private String sensitiveLevel;
    /** 行数 */
    private Long rowCount;
    /** 最后访问时间 */
    private String lastAccessTime;
    /** 访问次数 */
    private Long accessCount;
    /** 业务名称 */
    private String businessName;
    /** 业务描述 */
    private String businessDesc;

    // ===== V5.0 三套标签体系字段 =====
    // 2026-09-12 补：原先 DTO 缺这 6 个字段，导致「元数据工作台 → 编辑标签 → 保存」时
    // 前端提交的标签值被 Jackson 反序列化直接丢弃；Service 组装 Map 时又没有这些 key，
    // 最终 entity 对应属性为 null，而 update SQL 是**全量赋值**（无 <if> 保护）
    // → 已存在的标签列被静默清成 NULL（接口返回"保存成功"，但字段实际全丢）。

    /** 资产分类编码（ASSET_CATEGORY.CODE） */
    private String assetCategoryCode;
    /** 资产分类名称 */
    private String assetCategoryName;
    /** 安全分类编码（LABEL_DICT_SECURITY，LEVEL_TYPE=CATEGORY） */
    private String securityCategory;
    /** 安全级别编码（LABEL_DICT_SECURITY，LEVEL_TYPE=LEVEL） */
    private String securityLevel;
    /** 数仓分层编码（WAREHOUSE_LAYER_CONFIG.LAYER_CODE） */
    private String layerType;
    /** 业务域路径（冗余展示字段） */
    private String domainPath;

    // ===== V5.7 权责划分字段（业务 / IT / 数据 三条责任线） =====
    // 2026-11-06 补：元数据工作台「编辑标签 → 权责划分」改为 3 行 3 列，
    // 若 DTO 缺这些字段，Jackson 会直接丢弃前端提交值，而 update SQL 中
    // 这 8 列虽为条件更新（不传即不动），但用户填写的内容将永远存不进去。
    // 数据负责人沿用既有 ownerUser 字段，不在此重复定义。

    /** 业务负责单位 */
    private String bizOwnerDept;
    /** 业务负责领导 */
    private String bizOwnerLeader;
    /** 业务责任人 */
    private String bizOwnerUser;
    /** IT负责单位 */
    private String itOwnerDept;
    /** IT负责领导 */
    private String itOwnerLeader;
    /** IT责任人 */
    private String itOwnerUser;
    /** 数据负责单位 */
    private String dataOwnerDept;
    /** 数据负责领导 */
    private String dataOwnerLeader;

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

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessDesc() { return businessDesc; }
    public void setBusinessDesc(String businessDesc) { this.businessDesc = businessDesc; }

    public String getAssetCategoryCode() { return assetCategoryCode; }
    public void setAssetCategoryCode(String assetCategoryCode) { this.assetCategoryCode = assetCategoryCode; }

    public String getAssetCategoryName() { return assetCategoryName; }
    public void setAssetCategoryName(String assetCategoryName) { this.assetCategoryName = assetCategoryName; }

    public String getSecurityCategory() { return securityCategory; }
    public void setSecurityCategory(String securityCategory) { this.securityCategory = securityCategory; }

    public String getSecurityLevel() { return securityLevel; }
    public void setSecurityLevel(String securityLevel) { this.securityLevel = securityLevel; }

    public String getLayerType() { return layerType; }
    public void setLayerType(String layerType) { this.layerType = layerType; }

    public String getDomainPath() { return domainPath; }
    public void setDomainPath(String domainPath) { this.domainPath = domainPath; }

    // ===== V5.7 权责划分字段 getter/setter =====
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
}
