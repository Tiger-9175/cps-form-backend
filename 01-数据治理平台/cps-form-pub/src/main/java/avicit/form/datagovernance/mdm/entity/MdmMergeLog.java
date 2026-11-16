package avicit.form.datagovernance.mdm.entity;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 合并日志 (MDM_MERGE_LOG)
 *
 * @author MDM Team
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MdmMergeLog {

    private Long id;
    private Long recordId;
    private String mergeType;
    private Long sourceRecordId;
    private Long targetRecordId;
    private String mergeUser;
    private String mergeTime;
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public String getMergeType() { return mergeType; }
    public void setMergeType(String mergeType) { this.mergeType = mergeType; }

    public Long getSourceRecordId() { return sourceRecordId; }
    public void setSourceRecordId(Long sourceRecordId) { this.sourceRecordId = sourceRecordId; }

    public Long getTargetRecordId() { return targetRecordId; }
    public void setTargetRecordId(Long targetRecordId) { this.targetRecordId = targetRecordId; }

    public String getMergeUser() { return mergeUser; }
    public void setMergeUser(String mergeUser) { this.mergeUser = mergeUser; }

    public String getMergeTime() { return mergeTime; }
    public void setMergeTime(String mergeTime) { this.mergeTime = mergeTime; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return "MdmMergeLog{" +
                "id=" + id +
                ", recordId=" + recordId +
                ", mergeType='" + mergeType + '\'' +
                ", sourceRecordId=" + sourceRecordId +
                ", targetRecordId=" + targetRecordId +
                ", mergeUser='" + mergeUser + '\'' +
                ", mergeTime='" + mergeTime + '\'' +
                ", description='" + description + '\'' +
                '}';
    }
}
