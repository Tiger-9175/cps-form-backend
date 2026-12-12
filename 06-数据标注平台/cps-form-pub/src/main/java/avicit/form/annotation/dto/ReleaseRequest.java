package avicit.form.annotation.dto;

/** 数据集发布创建请求。 */
public class ReleaseRequest {

    private Long datasetId;
    private Integer datasetVersion;
    private String releaseType;
    private String releaseName;
    private Long templateId;
    private Long guidelineId;
    private String remark;

    public Long getDatasetId() { return datasetId; }
    public void setDatasetId(Long datasetId) { this.datasetId = datasetId; }

    public Integer getDatasetVersion() { return datasetVersion; }
    public void setDatasetVersion(Integer datasetVersion) { this.datasetVersion = datasetVersion; }

    public String getReleaseType() { return releaseType; }
    public void setReleaseType(String releaseType) { this.releaseType = releaseType; }

    public String getReleaseName() { return releaseName; }
    public void setReleaseName(String releaseName) { this.releaseName = releaseName; }

    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }

    public Long getGuidelineId() { return guidelineId; }
    public void setGuidelineId(Long guidelineId) { this.guidelineId = guidelineId; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
