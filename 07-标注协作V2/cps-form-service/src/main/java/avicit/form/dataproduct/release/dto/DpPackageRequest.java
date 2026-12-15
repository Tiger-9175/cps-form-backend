package avicit.form.dataproduct.release.dto;

/** 知识包 / 训练包创建请求。 */
public class DpPackageRequest {

    private Long releaseId;
    private String packageCode;
    /** 训练包格式：SFT / DPO / QA */
    private String format;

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
}
