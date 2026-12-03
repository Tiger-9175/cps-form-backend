package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 主数据记录 (MDM_RECORD)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmRecord {

    private Long id;
    private Long domainId;
    private String recordCode;
    private String recordName;
    private String status;
    private String isGolden;
    private String source;
    private String createTime;
    private String updateTime;

    // ===== 2026-11-23 补：表里存在但实体缺失的字段 =====
    // ATTRIBUTES_JSON 是主数据的业务字段值存储（CLOB），
    // 此前实体与 Mapper 都没有它，导致记录只能存编码+名称，业务字段值读不出来。
    /** 业务字段值（JSON 字符串） */
    private String attributesJson;
    /** 数据来源：MANUAL 手工录入 / COLLECT SQL采集 / IMPORT 批量导入 */
    private String dataSource;
    /** 校验状态：PASS / FAIL */
    private String validationStatus;
    /** 校验未通过的原因 */
    private String validationMsg;
    /** 合并时保留的源记录 ID 列表（逗号分隔），供追溯与拆分 */
    private String sourceRecordIds;
    /** 版本号（每次变更递增） */
    private Integer version;
    /** 合并后指向的黄金记录 ID；非空表示该记录已被合并（软删除） */
    private Long mergedInto;

    // ===== 2026-12-01 补：审计字段（CREATE_BY/UPDATE_BY/CREATE_TIME/UPDATE_TIME 表里一直存在）=====
    /** 创建人 */
    private String createBy;
    /** 更新人 */
    private String updateBy;

    /** 该数据由哪版字段映射产生（对应 SourceView.mappingVersion） */
    private Integer mappingVersion;



    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDomainId() { return domainId; }
    public void setDomainId(Long domainId) { this.domainId = domainId; }

    public String getRecordCode() { return recordCode; }
    public void setRecordCode(String recordCode) { this.recordCode = recordCode; }

    public String getRecordName() { return recordName; }
    public void setRecordName(String recordName) { this.recordName = recordName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getIsGolden() { return isGolden; }
    public void setIsGolden(String isGolden) { this.isGolden = isGolden; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    @Override
    public String toString() {
        return "MdmRecord{" +
                "id=" + id +
                ", domainId=" + domainId +
                ", recordCode='" + recordCode + '\'' +
                ", recordName='" + recordName + '\'' +
                ", status='" + status + '\'' +
                ", isGolden='" + isGolden + '\'' +
                ", source='" + source + '\'' +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                '}';
    }

    public String getAttributesJson() { return attributesJson; }
    public void setAttributesJson(String attributesJson) { this.attributesJson = attributesJson; }

    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }

    public String getValidationStatus() { return validationStatus; }
    public void setValidationStatus(String validationStatus) { this.validationStatus = validationStatus; }

    public String getValidationMsg() { return validationMsg; }
    public void setValidationMsg(String validationMsg) { this.validationMsg = validationMsg; }

    public String getSourceRecordIds() { return sourceRecordIds; }
    public void setSourceRecordIds(String sourceRecordIds) { this.sourceRecordIds = sourceRecordIds; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public Long getMergedInto() { return mergedInto; }
    public void setMergedInto(Long mergedInto) { this.mergedInto = mergedInto; }


    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public Integer getMappingVersion() { return mappingVersion; }
    public void setMappingVersion(Integer mappingVersion) { this.mappingVersion = mappingVersion; }
}
