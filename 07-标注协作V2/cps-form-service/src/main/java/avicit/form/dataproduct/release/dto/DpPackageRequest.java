package avicit.form.dataproduct.release.dto;

/** 知识包 / 训练包创建请求。 */
public class DpPackageRequest {

    private Long releaseId;
    private String packageCode;
    /** 训练包格式：SFT / DPO / QA */
    private String format;
    /** 知识包分块长度（字符），默认 500，范围 100-2000 */
    private Integer chunkSize;
    /** 知识包分块重叠长度（字符），默认 50，范围 0-200 */
    private Integer chunkOverlap;

    public Long getReleaseId() {
        return releaseId;
    }

    public void setReleaseId(Long releaseId) {
        this.releaseId = releaseId;
    }

    public String getPackageCode() {
        return packageCode;
    }

    public void setPackageCode(String packageCode) {
        this.packageCode = packageCode;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public Integer getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(Integer chunkSize) {
        this.chunkSize = chunkSize;
    }

    public Integer getChunkOverlap() {
        return chunkOverlap;
    }

    public void setChunkOverlap(Integer chunkOverlap) {
        this.chunkOverlap = chunkOverlap;
    }
}
