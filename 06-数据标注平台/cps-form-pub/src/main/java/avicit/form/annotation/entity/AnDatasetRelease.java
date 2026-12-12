package avicit.form.annotation.entity;

import java.util.Date;

/** 数据集发布物（AN_DATASET_RELEASE）。 */
public class AnDatasetRelease {

    private Long id;
    private String releaseCode;
    private Long datasetId;
    private Integer datasetVersion;
    private String releaseType;
    private String releaseName;
    private Long templateId;
    private Long guidelineId;
    private String schemaSnapshot;
    private String labelMap;
    private Integer itemCount;
    private String splitJson;
    private String statsJson;
    private String qualityReport;
    private String manifestJson;
    private String status;
    private String releasedBy;
    private Date releasedTime;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReleaseCode() { return releaseCode; }
    public void setReleaseCode(String releaseCode) { this.releaseCode = releaseCode; }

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

    public String getSchemaSnapshot() { return schemaSnapshot; }
    public void setSchemaSnapshot(String schemaSnapshot) { this.schemaSnapshot = schemaSnapshot; }

    public String getLabelMap() { return labelMap; }
    public void setLabelMap(String labelMap) { this.labelMap = labelMap; }

    public Integer getItemCount() { return itemCount; }
    public void setItemCount(Integer itemCount) { this.itemCount = itemCount; }

    public String getSplitJson() { return splitJson; }
    public void setSplitJson(String splitJson) { this.splitJson = splitJson; }

    public String getStatsJson() { return statsJson; }
    public void setStatsJson(String statsJson) { this.statsJson = statsJson; }

    public String getQualityReport() { return qualityReport; }
    public void setQualityReport(String qualityReport) { this.qualityReport = qualityReport; }

    public String getManifestJson() { return manifestJson; }
    public void setManifestJson(String manifestJson) { this.manifestJson = manifestJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReleasedBy() { return releasedBy; }
    public void setReleasedBy(String releasedBy) { this.releasedBy = releasedBy; }

    public Date getReleasedTime() { return releasedTime; }
    public void setReleasedTime(Date releasedTime) { this.releasedTime = releasedTime; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
