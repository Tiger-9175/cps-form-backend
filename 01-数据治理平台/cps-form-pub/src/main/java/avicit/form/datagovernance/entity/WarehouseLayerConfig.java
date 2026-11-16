package avicit.form.datagovernance.entity;

/**
 * 数仓分层规范配置实体 (WAREHOUSE_LAYER_CONFIG)
 *
 * <p>定义每一层的命名规范、建表规范、存储策略和生命周期，
 * 供建模平台发布时校验表名/字段/分区/TTL 是否符合分层规范。</p>
 *
 * @author datagovernance Team
 * @since 2026-08-01
 */
public class WarehouseLayerConfig {

    private Long id;
    /** 分层编码：ODS/DWD/DWS/DIM/ADS */
    private String layerCode;
    /** 分层中文名 */
    private String layerName;
    /** 层级顺序（1-5，从下到上） */
    private Integer layerOrder;
    /** 层级描述 */
    private String description;
    /** 表名前缀 */
    private String tablePrefix;
    /** 表名正则表达式 */
    private String tableNamePattern;
    /** 是否必须有表注释（1是/0否） */
    private Integer requireComment;
    /** 是否必须有字段注释（1是/0否） */
    private Integer requireFieldComment;
    /** 是否必须分区（1是/0否） */
    private Integer requirePartition;
    /** 推荐分区字段 */
    private String partitionCol;
    /** 是否必须主键（1是/0否） */
    private Integer requirePrimaryKey;
    /** 存储格式：ORC/PARQUET */
    private String storageFormat;
    /** 压缩方式：SNAPPY/ZSTD */
    private String compressType;
    /** 数据保留天数 */
    private Integer ttlDays;
    /** 是否启用（1是/0否） */
    private Integer enabled;
    private String createTime;
    private String updateTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLayerCode() { return layerCode; }
    public void setLayerCode(String layerCode) { this.layerCode = layerCode; }

    public String getLayerName() { return layerName; }
    public void setLayerName(String layerName) { this.layerName = layerName; }

    public Integer getLayerOrder() { return layerOrder; }
    public void setLayerOrder(Integer layerOrder) { this.layerOrder = layerOrder; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTablePrefix() { return tablePrefix; }
    public void setTablePrefix(String tablePrefix) { this.tablePrefix = tablePrefix; }

    public String getTableNamePattern() { return tableNamePattern; }
    public void setTableNamePattern(String tableNamePattern) { this.tableNamePattern = tableNamePattern; }

    public Integer getRequireComment() { return requireComment; }
    public void setRequireComment(Integer requireComment) { this.requireComment = requireComment; }

    public Integer getRequireFieldComment() { return requireFieldComment; }
    public void setRequireFieldComment(Integer requireFieldComment) { this.requireFieldComment = requireFieldComment; }

    public Integer getRequirePartition() { return requirePartition; }
    public void setRequirePartition(Integer requirePartition) { this.requirePartition = requirePartition; }

    public String getPartitionCol() { return partitionCol; }
    public void setPartitionCol(String partitionCol) { this.partitionCol = partitionCol; }

    public Integer getRequirePrimaryKey() { return requirePrimaryKey; }
    public void setRequirePrimaryKey(Integer requirePrimaryKey) { this.requirePrimaryKey = requirePrimaryKey; }

    public String getStorageFormat() { return storageFormat; }
    public void setStorageFormat(String storageFormat) { this.storageFormat = storageFormat; }

    public String getCompressType() { return compressType; }
    public void setCompressType(String compressType) { this.compressType = compressType; }

    public Integer getTtlDays() { return ttlDays; }
    public void setTtlDays(Integer ttlDays) { this.ttlDays = ttlDays; }

    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
}
