package avicit.form.datagovernance.entity;

/**
 * 标准文档附件实体 (STANDARD_ATTACHMENT)
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
public class StandardAttachment {

    private Long id;
    private Long itemId;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private byte[] fileBlob;
    private String parseStatus;
    private String parseResult;
    private String uploadTime;
    private String uploadBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public byte[] getFileBlob() { return fileBlob; }
    public void setFileBlob(byte[] fileBlob) { this.fileBlob = fileBlob; }

    public String getParseStatus() { return parseStatus; }
    public void setParseStatus(String parseStatus) { this.parseStatus = parseStatus; }

    public String getParseResult() { return parseResult; }
    public void setParseResult(String parseResult) { this.parseResult = parseResult; }

    public String getUploadTime() { return uploadTime; }
    public void setUploadTime(String uploadTime) { this.uploadTime = uploadTime; }

    public String getUploadBy() { return uploadBy; }
    public void setUploadBy(String uploadBy) { this.uploadBy = uploadBy; }
}
