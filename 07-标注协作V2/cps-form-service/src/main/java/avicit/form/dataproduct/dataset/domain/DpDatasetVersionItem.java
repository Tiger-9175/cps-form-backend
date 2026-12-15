package avicit.form.dataproduct.dataset.domain;

public class DpDatasetVersionItem {

    private Long id;
    private Long datasetVersionId;
    private Long itemId;
    private Long itemVersionId;
    private Integer itemNo;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDatasetVersionId() {
        return datasetVersionId;
    }

    public void setDatasetVersionId(Long datasetVersionId) {
        this.datasetVersionId = datasetVersionId;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getItemVersionId() {
        return itemVersionId;
    }

    public void setItemVersionId(Long itemVersionId) {
        this.itemVersionId = itemVersionId;
    }

    public Integer getItemNo() {
        return itemNo;
    }

    public void setItemNo(Integer itemNo) {
        this.itemNo = itemNo;
    }

}