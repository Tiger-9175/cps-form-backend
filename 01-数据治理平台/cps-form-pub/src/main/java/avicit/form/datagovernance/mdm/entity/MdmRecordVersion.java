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
}
