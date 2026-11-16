package avicit.form.resultshare.entity;

import avicit.form.resultshare.entity.BaseEntity;

/**
 * ResultSyncConfig —— 对应表 RS_SYNC_CONFIG（数据同步配置，一个成果类型最多一条）。
 *
 * <p>主键 / 创建时间 / 更新时间 / 创建人 / 更新人 继承自 {@link BaseEntity}。</p>
 *
 * <p>本表是「按 SQL 采集并增量存储」的配置入口：管理员在「字段配置」里维护源 SQL
 * 与列映射，在「成果维护」里点「执行同步」触发一次增量搬运。</p>
 */
public class ResultSyncConfig extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 目标成果类型（一个类型最多一条配置） */
    private Long categoryId;

    /** 源数据 SQL（仅允许单条 SELECT，由平台包装为内联视图） */
    private String sourceSql;

    /** 源主键表达式（单列或多列拼接），用于生成 RS_RECORD.EXTERNAL_ID */
    private String pkExpr;

    /** 增量列（必须是源结果集中的列名）；为空=全量差集模式，不推进游标 */
    private String watermarkColumn;

    /** 上次成功批次的增量列最大值（事务提交后推进） */
    private String lastWatermark;

    /** 复合游标：同水位值下的续传位点，防止同值多行被漏采 */
    private String lastExternalId;

    /** 采集记录入库状态：DRAFT（默认，需人工补全后发布）/ PUBLISHED */
    private String recordStatus;

    /** 单次同步最大行数，默认 500 */
    private Long maxRows;

    /** 自动同步间隔（分钟）；0 = 仅手动执行 */
    private Long syncIntervalMin;

    /** 全量对账间隔（分钟）；0 = 不对账 */
    private Long fullCheckIntervalMin;

    /** 上次全量对账时间 */
    private String lastFullCheckTime;

    /** ENABLED=启用在「成果维护」显示「执行同步」按钮 */
    private String status;

    /** 最近一次执行时间 */
    private String lastRunTime;

    /** 最近一次执行结果摘要（供「执行同步」二次确认弹窗展示） */
    private String lastResult;

    private String remark;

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
}
