package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 表结构变更日志实体 (TABLE_CHANGE_LOG)
 *
 * <p>继承 {@link BaseEntity}，自动获得 id/createTime/updateTime/createBy/updateBy 等审计字段。
 * 注意：TABLE_CHANGE_LOG 表的 DDL 中不含 CREATE_TIME/UPDATE_TIME/CREATE_BY/UPDATE_BY 列，
 * 因此 BaseEntity 的审计字段在查询时不会被填充（保持 null），仅用于框架兼容。</p>
 *
 * <p>P0 修复（2026-07-29）：依据权威 DDL 重新对齐字段映射：
 * <ul>
 *   <li>新增 tableOwner / oldValue / newValue / isConfirmed / remark / impactInfo 字段</li>
 *   <li>保留 detail / status / confirmedBy / confirmTime 字段（已标注 @Deprecated，DDL 无对应列）</li>
 * </ul>
 * </p>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableChangeLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表拥有者（DDL 列：TABLE_OWNER） */
    private String tableOwner;

    /** 表名（DDL 列：TABLE_NAME） */
    private String tableName;

    /** 表空间（DDL 列：TABLESPACE_NAME） */
    private String tablespace;

    /** 变更类型:ADD_TABLE/DROP_TABLE/ADD_COLUMN/DROP_COLUMN/MODIFY_COLUMN（DDL 列：CHANGE_TYPE） */
    private String changeType;

    /** 字段名（DDL 列：COLUMN_NAME） */
    private String columnName;

    /** 变更前值，CLOB 类型，可能存储完整 DDL 或字段定义（DDL 列：OLD_VALUE） */
    private String oldValue;

    /** 变更后值，CLOB 类型，可能存储完整 DDL 或字段定义（DDL 列：NEW_VALUE） */
    private String newValue;

    /** 变更时间（DDL 列：CHANGE_TIME，格式 yyyy-MM-dd HH:mm:ss） */
    private String changeTime;

    /** 确认状态：0-未确认，1-已确认，2-有异议（DDL 列：IS_CONFIRMED） */
    private Integer isConfirmed;

    /** 异议原因/备注（DDL 列：REMARK，仅 IS_CONFIRMED=2 时有值） */
    private String remark;

    /** 变更影响评估结果，JSON 格式（DDL 列：IMPACT_INFO） */
    private String impactInfo;

    // === 以下字段已废弃，DDL 中无对应列，保留仅为向后兼容，查询时不会被填充 ===

    /** @deprecated DDL 无 DETAIL 列，变更详情请使用 oldValue + newValue */
    @Deprecated
    private String detail;

    /** @deprecated DDL 无 STATUS 列，确认状态请使用 isConfirmed（0/1/2） */
    @Deprecated
    private String status;

    /** @deprecated DDL 无 CONFIRMED_BY 列 */
    @Deprecated
    private String confirmedBy;

    /** @deprecated DDL 无 CONFIRM_TIME 列 */
    @Deprecated
    private String confirmTime;

    // === Getter / Setter ===

    public String getTableOwner() { return tableOwner; }
    public void setTableOwner(String tableOwner) { this.tableOwner = tableOwner; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getTablespace() { return tablespace; }
    public void setTablespace(String tablespace) { this.tablespace = tablespace; }

    public String getChangeType() { return changeType; }
    public void setChangeType(String changeType) { this.changeType = changeType; }

    public String getColumnName() { return columnName; }
    public void setColumnName(String columnName) { this.columnName = columnName; }

    public String getOldValue() { return oldValue; }
    public void setOldValue(String oldValue) { this.oldValue = oldValue; }

    public String getNewValue() { return newValue; }
    public void setNewValue(String newValue) { this.newValue = newValue; }

    public String getChangeTime() { return changeTime; }
    public void setChangeTime(String changeTime) { this.changeTime = changeTime; }

    public Integer getIsConfirmed() { return isConfirmed; }
    public void setIsConfirmed(Integer isConfirmed) { this.isConfirmed = isConfirmed; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public String getImpactInfo() { return impactInfo; }
    public void setImpactInfo(String impactInfo) { this.impactInfo = impactInfo; }

    /** @deprecated 请使用 getOldValue() + getNewValue() */
    @Deprecated
    public String getDetail() { return detail; }
    @Deprecated
    public void setDetail(String detail) { this.detail = detail; }

    /** @deprecated 请使用 getIsConfirmed() */
    @Deprecated
    public String getStatus() { return status; }
    @Deprecated
    public void setStatus(String status) { this.status = status; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getConfirmedBy() { return confirmedBy; }
    @Deprecated
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }

    /** @deprecated DDL 无对应列 */
    @Deprecated
    public String getConfirmTime() { return confirmTime; }
    @Deprecated
    public void setConfirmTime(String confirmTime) { this.confirmTime = confirmTime; }

}
