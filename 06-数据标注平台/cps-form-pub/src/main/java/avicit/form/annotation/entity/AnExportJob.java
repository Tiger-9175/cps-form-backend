package avicit.form.annotation.entity;

import java.util.Date;

/** 导出任务（AN_EXPORT_JOB）。 */
public class AnExportJob {

    private Long id;
    private Long releaseId;
    private String format;
    private String filePath;
    private Long fileSize;
    private String checksum;
    private String status;
    private String message;
    private String createBy;
    private Date createTime;
    private Date finishTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReleaseId() { return releaseId; }
    public void setReleaseId(Long releaseId) { this.releaseId = releaseId; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public String getChecksum() { return checksum; }
    public void setChecksum(String checksum) { this.checksum = checksum; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
}
