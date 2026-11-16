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
}
