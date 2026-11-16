package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultAttachment —— 对应表 RESULT_ATTACHMENT（列注释取自库内 COMMENT）
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 */
public class ResultAttachment extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long resultId;

    private Long categoryId;

    /** 附件类字段键（=材料类别）；一个成果/一个材料类别下可有多个附件 */
    private String fieldKey;

    /** 材料类别显示名（=字段 fieldName 冗余，免 join） */
    private String materialName;

    /** 原始文件名（含中文） */
    private String fileName;

    /** PDF/DOCX/XLSX/PNG/...（大写） */
    private String fileType;

    /** 字节 */
    private Long fileSize;

    /** 磁盘相对路径（{category}/{yyyy}/{MM}/{uuid}.{ext}；存储根见 result-share.document.upload-dir） */
    private String storagePath;

    private String fileHash;

    private String uploadBy;

    private String uploadTime;

    /** 1=可在线预览(PDF/PNG/JPG/JPEG) / 0=降级下载（决策 A7） */
    private String previewable;

    /** 软删除标记：0 正常 / 1 已删 */
    private String delFlag;

    public Long getResultId() {
        return resultId;
    }

    public void setResultId(Long resultId) {
        this.resultId = resultId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public void setFieldKey(String fieldKey) {
        this.fieldKey = fieldKey;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public String getFileHash() {
        return fileHash;
    }

    public void setFileHash(String fileHash) {
        this.fileHash = fileHash;
    }

    public String getUploadBy() {
        return uploadBy;
    }

    public void setUploadBy(String uploadBy) {
        this.uploadBy = uploadBy;
    }

    public String getUploadTime() {
        return uploadTime;
    }

    public void setUploadTime(String uploadTime) {
        this.uploadTime = uploadTime;
    }

    public String getPreviewable() {
        return previewable;
    }

    public void setPreviewable(String previewable) {
        this.previewable = previewable;
    }

    public String getDelFlag() {
        return delFlag;
    }

    public void setDelFlag(String delFlag) {
        this.delFlag = delFlag;
    }

}
