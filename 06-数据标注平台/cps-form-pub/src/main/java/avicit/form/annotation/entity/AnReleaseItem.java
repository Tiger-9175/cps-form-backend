package avicit.form.annotation.entity;

import java.util.Date;

/** 发布物与样本映射（AN_RELEASE_ITEM），保证版本可复现。 */
public class AnReleaseItem {

    private Long id;
    private Long releaseId;
    private Long datasetItemId;
    private String split;
    private String contentHash;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReleaseId() { return releaseId; }
    public void setReleaseId(Long releaseId) { this.releaseId = releaseId; }

    public Long getDatasetItemId() { return datasetItemId; }
    public void setDatasetItemId(Long datasetItemId) { this.datasetItemId = datasetItemId; }

    public String getSplit() { return split; }
    public void setSplit(String split) { this.split = split; }

    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
