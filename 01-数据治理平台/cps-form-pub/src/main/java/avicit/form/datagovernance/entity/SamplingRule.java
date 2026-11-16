package avicit.form.datagovernance.entity;

/**
 * 采样规则实体 (SAMPLING_RULE)
 *
 * <p>P0 修复（2026-07-29）：依据权威 DDL 重新对齐字段映射：
 * <ul>
 *   <li>新增 sampleCount / frequencyCron / confidenceGrade 字段（DDL 真实列）</li>
 *   <li>保留 sampleSize / operator / description / updateTime 字段（已标注 @Deprecated，DDL 无对应列）</li>
 * </ul>
 * </p>
 *
 * @author datagovernance Team
 */
public class SamplingRule {

    private Long id;
    private String ruleName;
    /** 采样频率（DDL 列：FREQUENCY，值：DAILY/WEEKLY/MONTHLY/MANUAL） */
    private String frequency;
    /** Cron 表达式（DDL 列：FREQUENCY_CRON，可选） */
    private String frequencyCron;
    /** 置信度过滤（DDL 列：CONFIDENCE_GRADE，值：ALL/HIGH/MEDIUM/LOW，默认 ALL） */
    private String confidenceGrade;
    /** 每次抽样条数（DDL 列：SAMPLE_COUNT，默认 10） */
    private Long sampleCount;
    /** 启用状态（DDL 列：ENABLED，1启用/0禁用） */
    private String enabled;
    /** 范围类型（DDL 列：SCOPE_TYPE，值：ALL/TABLESPACE/TABLE） */
    private String scopeType;
    /** 范围配置 JSON（DDL 列：SCOPE_CONFIG） */
    private String scopeConfig;
    /** 最后执行时间（DDL 列：LAST_RUN_TIME） */
    private String lastRunTime;
    /** 创建时间（DDL 列：CREATE_TIME） */
    private String createTime;

    // === 以下字段已废弃，DDL 中无对应列，保留仅为向后兼容，查询时不会被填充 ===

    /** @deprecated DDL 无 SAMPLE_SIZE 列，请使用 sampleCount */
    @Deprecated
    private Long sampleSize;
    /** @deprecated DDL 无 OPERATOR 列 */
    @Deprecated
    private String operator;
    /** @deprecated DDL 无 DESCRIPTION 列 */
    @Deprecated
    private String description;
    /** @deprecated DDL 无 UPDATE_TIME 列 */
    @Deprecated
    private String updateTime;
    /** @deprecated DDL 无 TABLE_NAME 列 */
    @Deprecated
    private String tableName;
    /** @deprecated DDL 无 COLUMN_NAME 列 */
    @Deprecated
    private String columnName;
    /** @deprecated DDL 无 SAMPLING_METHOD 列 */
    @Deprecated
    private String samplingMethod;
    /** @deprecated DDL 无 RATE 列 */
    @Deprecated
    private Double rate;
    /** @deprecated DDL 无 RECORD_COUNT 列 */
    @Deprecated
    private Long recordCount;

    // === Getter / Setter ===

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getFrequencyCron() { return frequencyCron; }
    public void setFrequencyCron(String frequencyCron) { this.frequencyCron = frequencyCron; }

    public String getConfidenceGrade() { return confidenceGrade; }
    public void setConfidenceGrade(String confidenceGrade) { this.confidenceGrade = confidenceGrade; }

    public Long getSampleCount() { return sampleCount; }
    public void setSampleCount(Long sampleCount) { this.sampleCount = sampleCount; }

    public String getEnabled() { return enabled; }
    public void setEnabled(String enabled) { this.enabled = enabled; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public String getScopeConfig() { return scopeConfig; }
    public void setScopeConfig(String scopeConfig) { this.scopeConfig = scopeConfig; }

    public String getLastRunTime() { return lastRunTime; }
    public void setLastRunTime(String lastRunTime) { this.lastRunTime = lastRunTime; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    /** @deprecated 请使用 getSampleCount() */
    @Deprecated
    public Long getSampleSize() { return sampleSize; }
    @Deprecated
    public void setSampleSize(Long sampleSize) { this.sampleSize = sampleSize; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getOperator() { return operator; }
    @Deprecated
    public void setOperator(String operator) { this.operator = operator; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getDescription() { return description; }
    @Deprecated
    public void setDescription(String description) { this.description = description; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getUpdateTime() { return updateTime; }
    @Deprecated
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getTableName() { return tableName; }
    @Deprecated
    public void setTableName(String tableName) { this.tableName = tableName; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getColumnName() { return columnName; }
    @Deprecated
    public void setColumnName(String columnName) { this.columnName = columnName; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getSamplingMethod() { return samplingMethod; }
    @Deprecated
    public void setSamplingMethod(String samplingMethod) { this.samplingMethod = samplingMethod; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public Double getRate() { return rate; }
    @Deprecated
    public void setRate(Double rate) { this.rate = rate; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public Long getRecordCount() { return recordCount; }
    @Deprecated
    public void setRecordCount(Long recordCount) { this.recordCount = recordCount; }
}
