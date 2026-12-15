package avicit.form.dataproduct.release.domain;

/** 发布物条目（DP_RELEASE_ITEM），钉住样本版本与提交。 */
public class DpReleaseItem {

    private Long id;
    private Long releaseId;
    private Long itemId;
    private Long itemVersionId;
    private Long submissionId;
    private Integer itemNo;
    private String split;
    private String contentHash;
    private String qcStatus;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getReleaseId() {
        return releaseId;
    }

    public void setReleaseId(Long releaseId) {
        this.releaseId = releaseId;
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

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public Integer getItemNo() {
        return itemNo;
    }

    public void setItemNo(Integer itemNo) {
        this.itemNo = itemNo;
    }

    public String getSplit() {
        return split;
    }

    public void setSplit(String split) {
        this.split = split;
    }

    public String getContentHash() {
        return contentHash;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = contentHash;
    }

    public String getQcStatus() {
        return qcStatus;
    }

    public void setQcStatus(String qcStatus) {
        this.qcStatus = qcStatus;
    }
}
