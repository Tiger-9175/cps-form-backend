package avicit.form.resultshare.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 保存数据同步配置请求（POST /api/form/result-sync/config）。
 *
 * <p>映射为整体覆盖式保存：提交的 {@code mappings} 即最终映射集合，
 * 未出现在其中的历史字段会被自动解锁（恢复可编辑）。</p>
 */
public class ResultSyncConfigSaveRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标成果类型 */
    private Long categoryId;

    /** 源数据 SQL（仅允许单条 SELECT） */
    private String sourceSql;

    /** 增量列（源结果集列名）；为空=全量差集模式 */
    private String watermarkColumn;

    /** 采集记录入库状态：DRAFT / PUBLISHED，缺省 DRAFT */
    private String recordStatus;

    /** 单次同步最大行数，缺省 500 */
    private Long maxRows;

    /** 自动同步间隔（分钟）；0 = 仅手动 */
    private Long syncIntervalMin;

    /** 全量对账间隔（分钟）；0 = 不对账 */
    private Long fullCheckIntervalMin;

    /** ENABLED / DISABLED，缺省 ENABLED */
    private String status;

    private String remark;

    /** 列映射（至少一条，且至少一个 isPk=true） */
    private List<ResultSyncMappingRequest> mappings = new ArrayList<ResultSyncMappingRequest>();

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

    public String getWatermarkColumn() {
        return watermarkColumn;
    }

    public void setWatermarkColumn(String watermarkColumn) {
        this.watermarkColumn = watermarkColumn;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public List<ResultSyncMappingRequest> getMappings() {
        return mappings;
    }

    public void setMappings(List<ResultSyncMappingRequest> mappings) {
        this.mappings = mappings;
    }
}
