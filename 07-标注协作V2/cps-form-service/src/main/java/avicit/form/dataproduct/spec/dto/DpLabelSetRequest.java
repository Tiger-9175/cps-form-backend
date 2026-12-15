package avicit.form.dataproduct.spec.dto;

import java.util.List;

/** 标签集创建/更新请求。 */
public class DpLabelSetRequest {

    private String labelSetCode;
    private String labelSetName;
    private String dataType;
    private String remark;
    /** 创建时可选：一并写入的标签项。 */
    private List<DpLabelRequest> labels;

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

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public List<DpLabelRequest> getLabels() {
        return labels;
    }

    public void setLabels(List<DpLabelRequest> labels) {
        this.labels = labels;
    }
}
