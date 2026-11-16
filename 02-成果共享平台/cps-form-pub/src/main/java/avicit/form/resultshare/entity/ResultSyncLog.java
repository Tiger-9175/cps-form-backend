package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultSyncLog —— 对应表 RS_SYNC_LOG（每次「执行同步」一条执行日志）。
 *
 * <p>本表只记录批次级结果，不记录逐行明细。主键继承自 {@link BaseEntity}；
 * 表中无 CREATE_TIME/UPDATE_TIME 列，时间统一取 {@link #runTime}。</p>
 */
public class ResultSyncLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属同步配置 */
    private Long configId;

    /** 目标成果类型 */
    private Long categoryId;

    /** 操作人（X-User-Id） */
    private String operator;

    /** 本批游标扫描行数 */
    private Long rowsRead;

    /** 新增行数 */
    private Long inserted;

    /** 更新行数 */
    private Long updated;

    /** 跳过行数（指纹未变 / 记录已被人工删除） */
    private Long skipped;

    /** 失败行数（整批失败时等于 rowsRead） */
    private Long failed;

    /** 本批次被截断的字段值数量（超长按字节截断，非失败但要提示用户） */
    private Long truncatedCnt;

    /** 耗时（毫秒） */
    private Long elapsedMs;

    /** 本批起始水位 */
    private String watermarkFrom;

    /** 本批结束水位 */
    private String watermarkTo;

    /** SUCCESS / EMPTY / FAILED */
    private String resultStatus;

    /** 失败原因（ORA 错误摘要，截断至 2000） */
    private String errorMsg;

    /** 执行时间 */
    private String runTime;

    public Long getConfigId() {
        return configId;
    }

    public void setConfigId(Long configId) {
        this.configId = configId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public Long getRowsRead() {
        return rowsRead;
    }

    public void setRowsRead(Long rowsRead) {
        this.rowsRead = rowsRead;
    }

    public Long getInserted() {
        return inserted;
    }

    public void setInserted(Long inserted) {
        this.inserted = inserted;
    }

    public Long getUpdated() {
        return updated;
    }

    public void setUpdated(Long updated) {
        this.updated = updated;
    }

    public Long getSkipped() {
        return skipped;
    }

    public void setSkipped(Long skipped) {
        this.skipped = skipped;
    }

    public Long getTruncatedCnt() {
        return truncatedCnt;
    }

    public void setTruncatedCnt(Long truncatedCnt) {
        this.truncatedCnt = truncatedCnt;
    }

    public Long getFailed() {
        return failed;
    }

    public void setFailed(Long failed) {
        this.failed = failed;
    }

    public Long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(Long elapsedMs) {
        this.elapsedMs = elapsedMs;
    }

    public String getWatermarkFrom() {
        return watermarkFrom;
    }

    public void setWatermarkFrom(String watermarkFrom) {
        this.watermarkFrom = watermarkFrom;
    }

    public String getWatermarkTo() {
        return watermarkTo;
    }

    public void setWatermarkTo(String watermarkTo) {
        this.watermarkTo = watermarkTo;
    }

    public String getResultStatus() {
        return resultStatus;
    }

    public void setResultStatus(String resultStatus) {
        this.resultStatus = resultStatus;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public String getRunTime() {
        return runTime;
    }

    public void setRunTime(String runTime) {
        this.runTime = runTime;
    }
}
