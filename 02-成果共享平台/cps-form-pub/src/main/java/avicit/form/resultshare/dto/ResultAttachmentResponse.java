package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultAttachment;

import java.io.Serializable;

/**
 * 附件响应（下载 / 预览）。
 *
 * <p>字段名对前端友好：{@code recordId} 对应库内 {@code RESULT_ID}，
 * {@code contentType} 对应库内 {@code FILE_TYPE}。{@code downloadUrl}/{@code previewUrl}
 * 由实体主键派生，供前端直接使用（T03 附件接口实现）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
public class ResultAttachmentResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** 归属成果（对应 RESULT_ID） */
    private Long recordId;

    /** 附件类字段键（= 材料类别） */
    private String fieldKey;

    /** 原始文件名（含中文） */
    private String fileName;

    /** 字节数 */
    private Long fileSize;

    /** 内容类型 / 扩展（对应 FILE_TYPE，如 PDF/DOCX/PNG） */
    private String contentType;

    /** 1=可在线预览 / 0=降级下载 */
    private String previewable;

    private String uploadBy;

    private String uploadTime;

    /** 下载地址 */
    private String downloadUrl;

    /** 预览地址（不可预览时为 null） */
    private String previewUrl;

    /**
     * 由实体构造响应，并派生下载 / 预览地址。
     *
     * @param e 附件实体
     * @return 响应对象；入参为 null 时返回 null
     */
    public static ResultAttachmentResponse from(ResultAttachment e) {
        if (e == null) {
            return null;
        }
        ResultAttachmentResponse r = new ResultAttachmentResponse();
        r.id = e.getId();
        r.recordId = e.getResultId();
        r.fieldKey = e.getFieldKey();
        r.fileName = e.getFileName();
        r.fileSize = e.getFileSize();
        r.contentType = e.getFileType();
        r.previewable = e.getPreviewable();
        r.uploadBy = e.getUploadBy();
        r.uploadTime = e.getUploadTime();
        if (r.id != null) {
            r.downloadUrl = "/api/form/result-attachment/" + r.id + "/download";
            r.previewUrl = "1".equals(r.previewable)
                    ? "/api/form/result-attachment/" + r.id + "/preview" : null;
        }
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public void setFieldKey(String fieldKey) {
        this.fieldKey = fieldKey;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getPreviewable() {
        return previewable;
    }

    public void setPreviewable(String previewable) {
        this.previewable = previewable;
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

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }

    public String getPreviewUrl() {
        return previewUrl;
    }

    public void setPreviewUrl(String previewUrl) {
        this.previewUrl = previewUrl;
    }
}
