package avicit.form.annotation.dto;

/** 发布物样本快照：来自 AN_RELEASE_ITEM + AN_DATASET_ITEM，用于冻结导出。 */
public class ReleaseItemDetail {

    private Long datasetItemId;
    private Integer itemNo;
    private String itemKey;
    private String content;
    private String fileUrl;
    private String fileName;
    private String metaJson;
    private String split;
    private String contentHash;
    private Integer width;
    private Integer height;

    public Long getDatasetItemId() { return datasetItemId; }
    public void setDatasetItemId(Long datasetItemId) { this.datasetItemId = datasetItemId; }

    public Integer getItemNo() { return itemNo; }
    public void setItemNo(Integer itemNo) { this.itemNo = itemNo; }

    public String getItemKey() { return itemKey; }
    public void setItemKey(String itemKey) { this.itemKey = itemKey; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getMetaJson() { return metaJson; }
    public void setMetaJson(String metaJson) { this.metaJson = metaJson; }

    public String getSplit() { return split; }
    public void setSplit(String split) { this.split = split; }

    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }

    public Integer getWidth() { return width; }
    public void setWidth(Integer width) { this.width = width; }

    public Integer getHeight() { return height; }
    public void setHeight(Integer height) { this.height = height; }
}
