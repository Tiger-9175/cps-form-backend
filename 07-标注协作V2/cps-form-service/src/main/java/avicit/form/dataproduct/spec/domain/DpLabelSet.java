package avicit.form.dataproduct.spec.domain;

import java.util.Date;

/** 标签集（DP_LABEL_SET）。 */
public class DpLabelSet {

    private Long id;
    private String labelSetCode;
    private String labelSetName;
    private String dataType;
    private Integer versionNo;
    private String status;
    private String createBy;
    private Date createTime;
    private String remark;
    /** 非表字段：标签数量。 */
    private Integer labelCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getLabelSetCode() {
        return labelSetCode;
    }

    public void setLabelSetCode(String labelSetCode) {
        this.labelSetCode = labelSetCode;
    }

    public String getLabelSetName() {
        return labelSetName;
    }

    public void setLabelSetName(String labelSetName) {
        this.labelSetName = labelSetName;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getLabelCount() {
        return labelCount;
    }

    public void setLabelCount(Integer labelCount) {
        this.labelCount = labelCount;
    }
}
