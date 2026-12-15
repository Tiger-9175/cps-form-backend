package avicit.form.dataproduct.spec.domain;

/** 标签项（DP_LABEL）。 */
public class DpLabel {

    private Long id;
    private Long labelSetId;
    private String labelKey;
    private String labelName;
    private String color;
    private String parentKey;
    private Integer sortNo;
    private String metaJson;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getLabelSetId() {
        return labelSetId;
    }

    public void setLabelSetId(Long labelSetId) {
        this.labelSetId = labelSetId;
    }

    public String getLabelKey() {
        return labelKey;
    }

    public void setLabelKey(String labelKey) {
        this.labelKey = labelKey;
    }

    public String getLabelName() {
        return labelName;
    }

    public void setLabelName(String labelName) {
        this.labelName = labelName;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getParentKey() {
        return parentKey;
    }

    public void setParentKey(String parentKey) {
        this.parentKey = parentKey;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public String getMetaJson() {
        return metaJson;
    }

    public void setMetaJson(String metaJson) {
        this.metaJson = metaJson;
    }
}
