package avicit.form.resultshare.dto;

import avicit.form.resultshare.entity.ResultSyncConfig;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据同步配置响应（GET /api/form/result-sync/config）。
 */
public class ResultSyncConfigResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long categoryId;
    private String sourceSql;

    /** 由主键列自动生成的源主键表达式 */
    private String pkExpr;

    private String watermarkColumn;
    private String lastWatermark;
    private String lastExternalId;
    private String recordStatus;
    private Long maxRows;

    /** 自动同步间隔（分钟）；0 = 仅手动 */
    private Long syncIntervalMin;

    /** 全量对账间隔（分钟）；0 = 不对账 */
    private Long fullCheckIntervalMin;

    /** 上次全量对账时间 */
    private String lastFullCheckTime;
    private String status;
    private String lastRunTime;
    private String lastResult;
    private String remark;

    /** 是否可执行同步（配置启用 + 有映射 + 有主键列） */
    private boolean executable;

    private List<ResultSyncMappingResponse> mappings = new ArrayList<ResultSyncMappingResponse>();

    /**
     * 由实体构造响应（不含映射，映射由服务层填充）。
     *
     * @param e 配置实体
     * @return 响应；入参为 null 时返回 null
     */
    public static ResultSyncConfigResponse from(ResultSyncConfig e) {
        if (e == null) {
            return null;
        }
        ResultSyncConfigResponse r = new ResultSyncConfigResponse();
        r.id = e.getId();
        r.categoryId = e.getCategoryId();
        r.sourceSql = e.getSourceSql();
        r.pkExpr = e.getPkExpr();
        r.watermarkColumn = e.getWatermarkColumn();
        r.lastWatermark = e.getLastWatermark();
        r.lastExternalId = e.getLastExternalId();
        r.recordStatus = e.getRecordStatus();
        r.maxRows = e.getMaxRows();
        r.syncIntervalMin = e.getSyncIntervalMin() == null ? Long.valueOf(0L) : e.getSyncIntervalMin();
        r.fullCheckIntervalMin = e.getFullCheckIntervalMin() == null ? Long.valueOf(0L) : e.getFullCheckIntervalMin();
        r.lastFullCheckTime = e.getLastFullCheckTime();
        r.status = e.getStatus();
        r.lastRunTime = e.getLastRunTime();
        r.lastResult = e.getLastResult();
        r.remark = e.getRemark();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getSourceSql() {
        return sourceSql;
    }

    public void setSourceSql(String sourceSql) {
        this.sourceSql = sourceSql;
    }

    public String getPkExpr() {
        return pkExpr;
    }

    public void setPkExpr(String pkExpr) {
        this.pkExpr = pkExpr;
    }

    public String getWatermarkColumn() {
        return watermarkColumn;
    }

    public void setWatermarkColumn(String watermarkColumn) {
        this.watermarkColumn = watermarkColumn;
    }

    public String getLastWatermark() {
        return lastWatermark;
    }

    public void setLastWatermark(String lastWatermark) {
        this.lastWatermark = lastWatermark;
    }

    public String getLastExternalId() {
        return lastExternalId;
    }

    public void setLastExternalId(String lastExternalId) {
        this.lastExternalId = lastExternalId;
    }

    public String getRecordStatus() {
        return recordStatus;
    }

    public void setRecordStatus(String recordStatus) {
        this.recordStatus = recordStatus;
    }

    public Long getMaxRows() {
        return maxRows;
    }

    public void setMaxRows(Long maxRows) {
        this.maxRows = maxRows;
    }

    public Long getSyncIntervalMin() {
        return syncIntervalMin;
    }

    public void setSyncIntervalMin(Long syncIntervalMin) {
        this.syncIntervalMin = syncIntervalMin;
    }

    public Long getFullCheckIntervalMin() {
        return fullCheckIntervalMin;
    }

    public void setFullCheckIntervalMin(Long fullCheckIntervalMin) {
        this.fullCheckIntervalMin = fullCheckIntervalMin;
    }

    public String getLastFullCheckTime() {
        return lastFullCheckTime;
    }

    public void setLastFullCheckTime(String lastFullCheckTime) {
        this.lastFullCheckTime = lastFullCheckTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getLastRunTime() {
        return lastRunTime;
    }

    public void setLastRunTime(String lastRunTime) {
        this.lastRunTime = lastRunTime;
    }

    public String getLastResult() {
        return lastResult;
    }

    public void setLastResult(String lastResult) {
        this.lastResult = lastResult;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public boolean isExecutable() {
        return executable;
    }

    public void setExecutable(boolean executable) {
        this.executable = executable;
    }

    public List<ResultSyncMappingResponse> getMappings() {
        return mappings;
    }

    public void setMappings(List<ResultSyncMappingResponse> mappings) {
        this.mappings = mappings;
    }
}
