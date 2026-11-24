package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 版本历史 (MDM_RECORD_VERSION)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmRecordVersion {

    private Long id;
    private Long recordId;
    private Integer versionNo;
    private String recordData;
    private String changeType;
    private String changeUser;
    private String changeTime;
    private String description;

    // ===== 2026-11-23 补齐：表有列但实体缺失的映射 =====
    /** 该版本下的业务字段值快照（JSON），回滚时用于恢复 */
    private String attributesJson;
    /** 变更说明（CHANGE_DESC） */
    private String changeDesc;
    /** 版本号（VERSION 列） */
    private Integer version;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }

    public String getRecordData() { return recordData; }
    public void setRecordData(String recordData) { this.recordData = recordData; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }

    public String getChangeUser() { return changeUser; }
    public void setChangeUser(String changeUser) { this.changeUser = changeUser; }

    public String getChangeTime() { return changeTime; }
    public void setChangeTime(String changeTime) { this.changeTime = changeTime; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return "MdmRecordVersion{" +
                "id=" + id +
                ", recordId=" + recordId +
                ", versionNo=" + versionNo +
                ", recordData='" + recordData + '\'' +
                ", changeType='" + changeType + '\'' +
                ", changeUser='" + changeUser + '\'' +
                ", changeTime='" + changeTime + '\'' +
                ", description='" + description + '\'' +
                '}';
    }

    public String getAttributesJson() { return attributesJson; }
    public void setAttributesJson(String attributesJson) { this.attributesJson = attributesJson; }

    public String getChangeDesc() { return changeDesc; }
    public void setChangeDesc(String changeDesc) { this.changeDesc = changeDesc; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
