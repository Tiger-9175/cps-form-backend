package avicit.form.datagovernance.entity;

import java.io.Serializable;

/**
 * 水印溯源日志实体
 *
 * @author datagovernance Team
 * @since 2026-08-05
 */
public class WatermarkTraceLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 水印ID */
    private Long watermarkId;
    /** 水印内容 */
    private String watermarkContent;
    /** 泄露URL */
    private String leakUrl;
    /** 泄露时间 */
    private String leakTime;
    /** 发现人 */
    private String foundBy;
    /** 状态 */
    private String status;
    /** 处理结果 */
    private String handleResult;
    /** 创建时间 */
    private String createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getWatermarkId() { return watermarkId; }
    public void setWatermarkId(Long watermarkId) { this.watermarkId = watermarkId; }

    public String getWatermarkContent() { return watermarkContent; }
    public void setWatermarkContent(String watermarkContent) { this.watermarkContent = watermarkContent; }

    public String getLeakUrl() { return leakUrl; }
    public void setLeakUrl(String leakUrl) { this.leakUrl = leakUrl; }

    public String getLeakTime() { return leakTime; }
    public void setLeakTime(String leakTime) { this.leakTime = leakTime; }

    public String getFoundBy() { return foundBy; }
    public void setFoundBy(String foundBy) { this.foundBy = foundBy; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getHandleResult() { return handleResult; }
    public void setHandleResult(String handleResult) { this.handleResult = handleResult; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
}
