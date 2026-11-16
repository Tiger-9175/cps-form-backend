package avicit.form.datagovernance.entity;

import avicit.form.datagovernance.entity.BaseEntity;

/**
 * 表结构快照实体 (TABLE_SCHEMA_SNAPSHOT)
 *
 * <p>继承 {@link BaseEntity}，复用主键 id 与审计字段（createTime/updateTime/createBy/updateBy），
 * 本类仅保留业务字段。</p>
 *
 * <p>用于数据库 Schema 变更监控，记录每次扫描时各表字段的元数据快照，
 * 后续对比新旧快照即可发现表结构变更。</p>
 *
 * <p><b>字段映射</b>：</p>
 * <ul>
 *   <li>ID → id（BaseEntity）</li>
 *   <li>SNAPSHOT_TIME → snapshotTime（不属于审计字段，单独定义）</li>
 *   <li>IS_DELETED → isDeleted（软删除标记）</li>
 * </ul>
 *
 * @author datagovernance Team
 * @since 2026-07-28
 */
public class TableSchemaSnapshot extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 表 OWNER（schema 名） */
    private String tableOwner;
    /** 表名 */
    private String tableName;
    /** 表空间名 */
    private String tablespaceName;
    /** 列名 */
    private String columnName;
    /** 数据类型（VARCHAR2/NUMBER/DATE 等） */
    private String dataType;
    /** 数据长度 */
    private Integer dataLength;
    /** 是否可空（Y/N） */
    private String nullable;
    /** 列注释 */
    private String comments;
    /** 快照时间（yyyy-MM-dd HH:mm:ss） */
    private String snapshotTime;
    /** 是否已删除（0=有效，1=已删除） */
    private Integer isDeleted;

    public String getTableOwner() {
        return tableOwner;
    }

    public void setTableOwner(String tableOwner) {
        this.tableOwner = tableOwner;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTablespaceName() {
        return tablespaceName;
    }

    public void setTablespaceName(String tablespaceName) {
        this.tablespaceName = tablespaceName;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public Integer getDataLength() {
        return dataLength;
    }

    public void setDataLength(Integer dataLength) {
        this.dataLength = dataLength;
    }

    public String getNullable() {
        return nullable;
    }

    public void setNullable(String nullable) {
        this.nullable = nullable;
    }

    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

    public String getSnapshotTime() {
        return snapshotTime;
    }

    public void setSnapshotTime(String snapshotTime) {
        this.snapshotTime = snapshotTime;
    }

    public Integer getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
    }
}
