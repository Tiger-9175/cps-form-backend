package avicit.form.dataproduct.dataset.dto;

import java.util.List;

public class DpDatasetVersionRequest {

    private String versionName;
    private List<Long> itemIds;
    private String remark;

    public String getVersionName() {
        return versionName;
    }

    public void setVersionName(String versionName) {
        this.versionName = versionName;
    }

    public List<Long> getItemIds() {
        return itemIds;
    }

    public void setItemIds(List<Long> itemIds) {
        this.itemIds = itemIds;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

}